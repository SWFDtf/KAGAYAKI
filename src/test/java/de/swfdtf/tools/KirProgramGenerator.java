package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;

/**
 * Erzeugt deterministische, terminierende vJava-Programme der skalaren Teilsprache ({@code Int}/{@code Float}/
 * {@code Bool}) für Differential-Tests (KIR-Interpreter gegen AST-Interpreter und Bytecode).
 *
 * <p>Garantien: Schleifen haben einen eigenen, nicht zuweisbaren Zähler mit kleiner Obergrenze, Funktionen rufen nur
 * früher definierte Funktionen auf (keine Rekursion), Ganzzahldivisoren haben die Form {@code e * e + 1} und sind
 * damit nie {@code 0} oder {@code -1}.</p>
 */
final class KirProgramGenerator {

    /** Signatur einer erzeugten Funktion. */
    record Fn(String name, List<Character> params, char ret) {
    }

    /** Ein erzeugtes Programm. */
    record Program(String module, String source, List<Fn> functions) {
    }

    private record Var(String name, char type, boolean assignable) {
    }

    private final Random rnd;
    private final StringBuilder sb = new StringBuilder();
    private final List<Fn> fns = new ArrayList<>();
    private final List<Var> vars = new ArrayList<>();
    private int counter;

    KirProgramGenerator(long seed) {
        this.rnd = random(seed);
    }

    /** Zufallsquelle mit gemischtem Seed (aufeinanderfolgende Seeds von {@link Random} sind korreliert). */
    static Random random(long seed) {
        return new Random(new SplittableRandom(seed).nextLong());
    }

    /**
     * Erzeugt ein Programm.
     *
     * @param index laufende Nummer (Modulname)
     * @return Programm
     */
    Program generate(int index) {
        String module = "gen" + index;
        sb.append("module ").append(module).append('\n');
        int count = 1 + rnd.nextInt(3);
        for (int i = 0; i < count; i++) {
            function("f" + i);
        }
        return new Program(module, sb.toString(), List.copyOf(fns));
    }

    private static String typeName(char t) {
        return t == 'i' ? "Int" : t == 'f' ? "Float" : "Bool";
    }

    private char randomType() {
        return "iifb".charAt(rnd.nextInt(4));
    }

    private void line(int indent, String text) {
        sb.append("    ".repeat(indent)).append(text).append('\n');
    }

    private void function(String name) {
        vars.clear();
        int n = rnd.nextInt(4);
        List<Character> params = new ArrayList<>();
        StringBuilder sig = new StringBuilder();
        for (int i = 0; i < n; i++) {
            char t = randomType();
            params.add(t);
            String p = "p" + i;
            vars.add(new Var(p, t, false));
            sig.append(i > 0 ? ", " : "").append(p).append(": ").append(typeName(t));
        }
        char ret = randomType();
        line(0, "def " + name + "(" + sig + ") -> " + typeName(ret) + ":");
        int mark = vars.size();
        int stmts = 1 + rnd.nextInt(3);
        for (int i = 0; i < stmts; i++) {
            statement(1, 0, ret);
        }
        line(1, "return " + expr(ret, 0));
        while (vars.size() > mark) {
            vars.remove(vars.size() - 1);
        }
        fns.add(new Fn(name, List.copyOf(params), ret));
    }

    private void block(int indent, int depth, char ret) {
        int mark = vars.size();
        int stmts = 1 + rnd.nextInt(2);
        for (int i = 0; i < stmts; i++) {
            statement(indent, depth, ret);
        }
        while (vars.size() > mark) {
            vars.remove(vars.size() - 1);
        }
    }

    private void statement(int indent, int depth, char ret) {
        int kind = rnd.nextInt(depth >= 2 ? 3 : 7);
        switch (kind) {
            case 0, 1 -> {
                char t = randomType();
                boolean mutable = rnd.nextBoolean();
                String name = "v" + counter++;
                line(indent, (mutable ? "var " : "let ") + name + " = " + expr(t, 0));
                vars.add(new Var(name, t, mutable));
            }
            case 2 -> {
                List<Var> targets = new ArrayList<>();
                for (Var v : vars) {
                    if (v.assignable()) {
                        targets.add(v);
                    }
                }
                if (targets.isEmpty()) {
                    line(indent, "let v" + counter + " = " + expr('i', 0));
                    vars.add(new Var("v" + counter++, 'i', false));
                } else {
                    Var v = targets.get(rnd.nextInt(targets.size()));
                    line(indent, v.name() + " = " + expr(v.type(), 0));
                }
            }
            case 3, 4 -> {
                line(indent, "if " + expr('b', 0) + ":");
                block(indent + 1, depth + 1, ret);
                if (rnd.nextInt(3) == 0) {
                    line(indent, "elif " + expr('b', 0) + ":");
                    block(indent + 1, depth + 1, ret);
                }
                if (rnd.nextBoolean()) {
                    line(indent, "else:");
                    block(indent + 1, depth + 1, ret);
                }
            }
            case 5 -> {
                String counterName = "c" + counter++;
                line(indent, "var " + counterName + " = 0");
                line(indent, "while " + counterName + " < " + (1 + rnd.nextInt(4)) + ":");
                vars.add(new Var(counterName, 'i', false));
                block(indent + 1, depth + 1, ret);
                line(indent + 1, counterName + " = " + counterName + " + 1");
            }
            default -> {
                line(indent, "if " + expr('b', 0) + ":");
                line(indent + 1, "return " + expr(ret, 0));
            }
        }
    }

    private List<Var> varsOf(char t) {
        List<Var> out = new ArrayList<>();
        for (Var v : vars) {
            if (v.type() == t) {
                out.add(v);
            }
        }
        return out;
    }

    private String expr(char t, int depth) {
        if (depth >= 2 || rnd.nextInt(4) == 0) {
            return leaf(t);
        }
        return switch (t) {
            case 'i' -> intExpr(depth);
            case 'f' -> floatExpr(depth);
            default -> boolExpr(depth);
        };
    }

    private String leaf(char t) {
        List<Var> candidates = varsOf(t);
        if (!candidates.isEmpty() && rnd.nextInt(3) != 0) {
            return candidates.get(rnd.nextInt(candidates.size())).name();
        }
        return switch (t) {
            case 'i' -> intLiteral();
            case 'f' -> {
                String[] pool = {"0.0", "0.5", "1.0", "2.25", "3.0", "100.5", "1.0e10", "0.001", "7.75"};
                yield pool[rnd.nextInt(pool.length)];
            }
            default -> rnd.nextBoolean() ? "true" : "false";
        };
    }

    private String intLiteral() {
        int pick = rnd.nextInt(8);
        if (pick == 0) {
            return "9223372036854775807";
        }
        if (pick == 1) {
            return "4294967296";
        }
        return pick == 2 ? "(-" + rnd.nextInt(50) + ")" : Integer.toString(rnd.nextInt(40));
    }

    private String intExpr(int depth) {
        int kind = rnd.nextInt(8);
        String a = expr('i', depth + 1);
        return switch (kind) {
            case 0 -> "(" + a + " + " + expr('i', depth + 1) + ")";
            case 1 -> "(" + a + " - " + expr('i', depth + 1) + ")";
            case 2 -> "(" + a + " * " + expr('i', depth + 1) + ")";
            case 3 -> safeDivision(a, "/", depth);
            case 4 -> safeDivision(a, "%", depth);
            case 5 -> "(if " + expr('b', depth + 1) + " then " + a + " else " + expr('i', depth + 1) + ")";
            case 6 -> "toInt(" + expr('f', depth + 1) + ")";
            default -> orElse(call('i', depth), "(-" + a + ")");
        };
    }

    private String safeDivision(String dividend, String op, int depth) {
        String d = expr('i', depth + 1);
        return "(" + dividend + " " + op + " (" + d + " * " + d + " + 1))";
    }

    private static String orElse(String value, String fallback) {
        return value != null ? value : fallback;
    }

    private String floatExpr(int depth) {
        int kind = rnd.nextInt(8);
        String a = expr('f', depth + 1);
        return switch (kind) {
            case 0 -> "(" + a + " + " + expr('f', depth + 1) + ")";
            case 1 -> "(" + a + " - " + expr('f', depth + 1) + ")";
            case 2 -> "(" + a + " * " + expr('f', depth + 1) + ")";
            case 3 -> "(" + a + " / " + expr('f', depth + 1) + ")";
            case 4 -> "sqrt(" + a + ")";
            case 5 -> "toFloat(" + expr('i', depth + 1) + ")";
            case 6 -> "(if " + expr('b', depth + 1) + " then " + a + " else " + expr('f', depth + 1) + ")";
            default -> orElse(call('f', depth), "(-" + a + ")");
        };
    }

    private String comparison(char type, int depth) {
        String[] ops = {"<", "<=", ">", ">=", "==", "!="};
        return "(" + expr(type, depth + 1) + " " + ops[rnd.nextInt(ops.length)] + " " + expr(type, depth + 1) + ")";
    }

    private String boolExpr(int depth) {
        int kind = rnd.nextInt(7);
        return switch (kind) {
            case 0 -> comparison('i', depth);
            case 1 -> comparison('f', depth);
            case 2 -> "(" + expr('b', depth + 1) + " && " + expr('b', depth + 1) + ")";
            case 3 -> "(" + expr('b', depth + 1) + " || " + expr('b', depth + 1) + ")";
            case 4 -> "!" + expr('b', depth + 1);
            case 5 -> "(" + expr('b', depth + 1) + (rnd.nextBoolean() ? " == " : " != ") + expr('b', depth + 1) + ")";
            default -> orElse(call('b', depth), comparison('i', depth));
        };
    }

    /** Aufruf einer früher definierten Funktion mit passendem Rückgabetyp oder {@code null}. */
    private String call(char ret, int depth) {
        List<Fn> candidates = new ArrayList<>();
        for (Fn f : fns) {
            if (f.ret() == ret) {
                candidates.add(f);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        Fn f = candidates.get(rnd.nextInt(candidates.size()));
        StringBuilder args = new StringBuilder();
        for (int i = 0; i < f.params().size(); i++) {
            args.append(i > 0 ? ", " : "").append(expr(f.params().get(i), depth + 1));
        }
        return f.name() + "(" + args + ")";
    }
}
