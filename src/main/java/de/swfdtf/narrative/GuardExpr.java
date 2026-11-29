package de.swfdtf.narrative;

import java.util.List;
import java.util.Objects;

/**
 * Unveränderlicher Ausdrucksbaum einer Kantenbedingung im Story-Flowchart-IR ({@code #4222}).
 *
 * <p>Der Baum wird aus dem vJava-Bedingungstext ({@code if}, {@code menu}-Optionen mit {@code if}, {@code match})
 * erzeugt. Literale behalten ihren Quelltext, damit die Serialisierung bitgenau bleibt (keine Gleitkomma-Umwandlung).
 * Nicht unterstützte Syntax (z. B. Ternär-Operator) wird verlustfrei als {@link Raw} erhalten; der Parser
 * ist {@link ConditionGuard#parse(String)}.</p>
 */
public sealed interface GuardExpr permits GuardExpr.Literal, GuardExpr.Ref, GuardExpr.Unary, GuardExpr.Binary,
        GuardExpr.Call, GuardExpr.Member, GuardExpr.Index, GuardExpr.Raw {

    /** Art eines Literals. */
    enum LiteralKind {
        /** Ganz- oder Gleitkommazahl im Quelltext. */
        NUMBER,
        /** Zeichenkette (Inhalt ohne Anführungszeichen, Escapes unverändert). */
        STRING,
        /** {@code true}/{@code false} bzw. {@code True}/{@code False}. */
        BOOLEAN,
        /** {@code null}/{@code None}. */
        NULL
    }

    /**
     * Literal mit unverändertem Quelltext.
     *
     * @param kind Literal-Art
     * @param text Quelltext (bei Zeichenketten ohne Anführungszeichen)
     */
    record Literal(LiteralKind kind, String text) implements GuardExpr {
        /** Prüft die Komponenten. */
        public Literal {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(text, "text");
        }
    }

    /**
     * Referenz auf eine Story-Variable bzw. ein Flag.
     *
     * @param name Bezeichner
     */
    record Ref(String name) implements GuardExpr {
        /** Prüft die Komponenten. */
        public Ref {
            Objects.requireNonNull(name, "name");
        }
    }

    /**
     * Einstelliger Operator ({@code not}, {@code !}, {@code -}).
     *
     * @param op      normalisierter Operator ({@code !} oder {@code -})
     * @param operand Operand
     */
    record Unary(String op, GuardExpr operand) implements GuardExpr {
        /** Prüft die Komponenten. */
        public Unary {
            Objects.requireNonNull(op, "op");
            Objects.requireNonNull(operand, "operand");
        }
    }

    /**
     * Zweistelliger Operator; {@code and}/{@code or} werden auf {@code &&}/{@code ||} normalisiert.
     *
     * @param op    Operator
     * @param left  linker Operand
     * @param right rechter Operand
     */
    record Binary(String op, GuardExpr left, GuardExpr right) implements GuardExpr {
        /** Prüft die Komponenten. */
        public Binary {
            Objects.requireNonNull(op, "op");
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
        }
    }

    /**
     * Funktionsaufruf.
     *
     * @param callee aufgerufener Ausdruck
     * @param args   Argumente
     */
    record Call(GuardExpr callee, List<GuardExpr> args) implements GuardExpr {
        /** Prüft die Komponenten und kopiert die Argumentliste. */
        public Call {
            Objects.requireNonNull(callee, "callee");
            args = List.copyOf(args);
        }
    }

    /**
     * Feldzugriff {@code target.name}.
     *
     * @param target Zielausdruck
     * @param name   Feldname
     */
    record Member(GuardExpr target, String name) implements GuardExpr {
        /** Prüft die Komponenten. */
        public Member {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(name, "name");
        }
    }

    /**
     * Indexzugriff {@code target[index]}.
     *
     * @param target Zielausdruck
     * @param index  Indexausdruck
     */
    record Index(GuardExpr target, GuardExpr index) implements GuardExpr {
        /** Prüft die Komponenten. */
        public Index {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(index, "index");
        }
    }

    /**
     * Nicht strukturiert zerlegbarer Ausdruck, verlustfrei als Quelltext erhalten.
     *
     * @param source Quelltext
     */
    record Raw(String source) implements GuardExpr {
        /** Prüft die Komponenten. */
        public Raw {
            Objects.requireNonNull(source, "source");
        }
    }

    /**
     * Gibt den Ausdruck kanonisch (voll geklammert) aus.
     *
     * @param expr Ausdruck
     * @return kanonischer Text
     */
    static String print(GuardExpr expr) {
        return switch (expr) {
            case Literal l -> l.kind() == LiteralKind.STRING ? "\"" + l.text() + "\"" : l.text();
            case Ref r -> r.name();
            case Unary u -> u.op() + "(" + print(u.operand()) + ")";
            case Binary b -> "(" + print(b.left()) + " " + b.op() + " " + print(b.right()) + ")";
            case Call c -> {
                StringBuilder sb = new StringBuilder(print(c.callee())).append('(');
                for (int i = 0; i < c.args().size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(print(c.args().get(i)));
                }
                yield sb.append(')').toString();
            }
            case Member m -> print(m.target()) + "." + m.name();
            case Index ix -> print(ix.target()) + "[" + print(ix.index()) + "]";
            case Raw raw -> "<raw:" + raw.source() + ">";
        };
    }
}
