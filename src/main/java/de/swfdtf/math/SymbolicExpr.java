package de.swfdtf.math;

import java.util.Map;

/**
 * Symbolische Ausdrücke mit Differentiation und Vereinfachung ({@code #1217}).
 *
 * <p>Der Ausdrucksbaum ist unveränderlich. Die Konstruktorhelfer {@link #add}, {@link #mul} und {@link #pow} falten
 * Konstanten, entfernen neutrale Elemente und ziehen Konstanten nach vorn ({@code a·(3·t²)} wird {@code 3·(a·t²)}).
 * {@link #derivative} liefert damit für {@code a·t³ + b·t² + c·t} direkt {@code 3*a*t^2 + 2*b*t + c} als Baum.
 * Die Erzeugung von JVM-Instruktionen aus dem Baum ist nicht enthalten.</p>
 */
public sealed interface SymbolicExpr {

    /**
     * Konstante.
     *
     * @param value Wert
     */
    record Const(double value) implements SymbolicExpr {
    }

    /**
     * Variable.
     *
     * @param name Name
     */
    record Var(String name) implements SymbolicExpr {
    }

    /**
     * Summe.
     *
     * @param left  linker Summand
     * @param right rechter Summand
     */
    record Add(SymbolicExpr left, SymbolicExpr right) implements SymbolicExpr {
    }

    /**
     * Produkt.
     *
     * @param left  linker Faktor
     * @param right rechter Faktor
     */
    record Mul(SymbolicExpr left, SymbolicExpr right) implements SymbolicExpr {
    }

    /**
     * Ganzzahlige Potenz.
     *
     * @param base Basis
     * @param exp  Exponent (nicht negativ)
     */
    record Pow(SymbolicExpr base, int exp) implements SymbolicExpr {
    }

    /**
     * Konstante.
     *
     * @param v Wert
     * @return Konstantenknoten
     */
    static SymbolicExpr constant(double v) {
        return new Const(v);
    }

    /**
     * Variable.
     *
     * @param name Name
     * @return Variablenknoten
     */
    static SymbolicExpr var(String name) {
        return new Var(name);
    }

    /**
     * Summe mit Vereinfachung.
     *
     * @param a erster Summand
     * @param b zweiter Summand
     * @return vereinfachte Summe
     */
    static SymbolicExpr add(SymbolicExpr a, SymbolicExpr b) {
        if (isConst(a, 0.0)) {
            return b;
        }
        if (isConst(b, 0.0)) {
            return a;
        }
        if (a instanceof Const ca && b instanceof Const cb) {
            return new Const(ca.value() + cb.value());
        }
        return new Add(a, b);
    }

    /**
     * Produkt mit Vereinfachung (Konstanten nach vorn, Produktkette abflachen).
     *
     * @param a erster Faktor
     * @param b zweiter Faktor
     * @return vereinfachtes Produkt
     */
    static SymbolicExpr mul(SymbolicExpr a, SymbolicExpr b) {
        if (isConst(a, 0.0) || isConst(b, 0.0)) {
            return new Const(0.0);
        }
        if (isConst(a, 1.0)) {
            return b;
        }
        if (isConst(b, 1.0)) {
            return a;
        }
        if (a instanceof Const ca && b instanceof Const cb) {
            return new Const(ca.value() * cb.value());
        }
        if (a instanceof Const ka && b instanceof Mul(SymbolicExpr c0, SymbolicExpr r0) && c0 instanceof Const kc) {
            return new Mul(new Const(ka.value() * kc.value()), r0);
        }
        if (b instanceof Mul(SymbolicExpr c, SymbolicExpr r) && c instanceof Const cc) {
            return new Mul(cc, mul(a, r));
        }
        if (a instanceof Const) {
            return new Mul(a, b);
        }
        if (b instanceof Const) {
            return new Mul(b, a);
        }
        return new Mul(a, b);
    }

    /**
     * Potenz mit Vereinfachung.
     *
     * @param base Basis
     * @param n    Exponent (nicht negativ)
     * @return vereinfachte Potenz
     * @throws IllegalArgumentException bei negativem Exponenten
     */
    static SymbolicExpr pow(SymbolicExpr base, int n) {
        if (n < 0) {
            throw new IllegalArgumentException("negative exponents are not supported");
        }
        if (n == 0) {
            return new Const(1.0);
        }
        if (n == 1) {
            return base;
        }
        if (base instanceof Const c) {
            return new Const(Math.pow(c.value(), n));
        }
        return new Pow(base, n);
    }

    /**
     * Ableitung nach {@code var}.
     *
     * @param e   Ausdruck
     * @param var Variablenname
     * @return vereinfachte Ableitung
     */
    static SymbolicExpr derivative(SymbolicExpr e, String var) {
        return switch (e) {
            case Const c -> new Const(0.0);
            case Var v -> new Const(v.name().equals(var) ? 1.0 : 0.0);
            case Add a -> add(derivative(a.left(), var), derivative(a.right(), var));
            case Mul m -> add(mul(derivative(m.left(), var), m.right()), mul(m.left(), derivative(m.right(), var)));
            case Pow p -> mul(new Const(p.exp()), mul(pow(p.base(), p.exp() - 1), derivative(p.base(), var)));
        };
    }

    /**
     * Numerische Auswertung.
     *
     * @param e   Ausdruck
     * @param env Variablenwerte
     * @return Wert
     * @throws IllegalArgumentException bei unbelegter Variable
     */
    static double eval(SymbolicExpr e, Map<String, Double> env) {
        return switch (e) {
            case Const c -> c.value();
            case Var v -> {
                Double val = env.get(v.name());
                if (val == null) {
                    throw new IllegalArgumentException("unbound variable " + v.name());
                }
                yield val;
            }
            case Add a -> eval(a.left(), env) + eval(a.right(), env);
            case Mul m -> eval(m.left(), env) * eval(m.right(), env);
            case Pow p -> Math.pow(eval(p.base(), env), p.exp());
        };
    }

    /**
     * Infix-Darstellung mit minimalen Klammern.
     *
     * @param e Ausdruck
     * @return Text
     */
    static String format(SymbolicExpr e) {
        return switch (e) {
            case Const c -> c.value() == Math.rint(c.value()) && Math.abs(c.value()) < 1e15
                    ? Long.toString((long) c.value()) : Double.toString(c.value());
            case Var v -> v.name();
            case Add a -> format(a.left()) + " + " + format(a.right());
            case Mul m -> factor(m.left()) + "*" + factor(m.right());
            case Pow p -> factor(p.base()) + "^" + p.exp();
        };
    }

    private static String factor(SymbolicExpr e) {
        return e instanceof Add ? "(" + format(e) + ")" : format(e);
    }

    private static boolean isConst(SymbolicExpr e, double v) {
        return e instanceof Const c && c.value() == v;
    }
}
