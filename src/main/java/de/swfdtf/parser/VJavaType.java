package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Semantischer Typ der vJava-Kernsprache für die Hindley-Milner-Inferenz ({@code #1022}).
 *
 * <p>Primitive: {@code Int} (64-Bit-Ganzzahl), {@code Float} (64-Bit-IEEE-754), {@code Bool}, {@code String},
 * {@code Unit}; Konstruktoren wie {@code Async[T]} und benutzerdefinierte ADTs; Funktionstypen; Typvariablen mit
 * optionaler Operator-Einschränkung ({@link Constraint}).</p>
 */
public sealed interface VJavaType permits VJavaType.Con, VJavaType.Fun, VJavaType.Var {

    /** Primitiver Typ {@code Int}. */
    Con INT = new Con("Int", "Int", List.of());
    /** Primitiver Typ {@code Float}. */
    Con FLOAT = new Con("Float", "Float", List.of());
    /** Primitiver Typ {@code Bool}. */
    Con BOOL = new Con("Bool", "Bool", List.of());
    /** Primitiver Typ {@code String}. */
    Con STRING = new Con("String", "String", List.of());
    /** Einheitstyp {@code Unit}. */
    Con UNIT = new Con("Unit", "Unit", List.of());
    /** Name des Coroutine-Typkonstruktors {@code Async[T]}. */
    String ASYNC = "Async";

    /** Konstruktor-Kennung des optionalen Typs {@code T?}. */
    String NULLABLE = "Nullable";

    /** Konstruktor-Kennung des Listentyps {@code List[T]}. */
    String LIST = "List";

    /** Konstruktor-Kennung von Tupeltypen ({@code Tuple} plus Stelligkeit). */
    String TUPLE = "Tuple";

    /** Konstruktor-Kennung flacher Union-Typen {@code A | B} ({@code #1036}). */
    String UNION = "Union";

    /** Name des Kanaltyps {@code Channel[T]} ({@code #1032}). */
    String CHANNEL = "Channel";

    /** Typ des Handles eines {@code task_scope} ({@code #1033}). */
    Con TASK_SCOPE = new Con("TaskScope", "TaskScope", List.of());

    /**
     * Kanaltyp {@code Channel[T]}.
     *
     * @param element Nachrichtentyp
     * @return Kanaltyp
     */
    static Con channel(VJavaType element) {
        return new Con(CHANNEL, CHANNEL, List.of(element));
    }

    /**
     * Flacher Union-Typ {@code A | B | ...}.
     *
     * @param members Mitglieder (mindestens zwei)
     * @return Union-Typ
     */
    static Con union(List<VJavaType> members) {
        return new Con(UNION, UNION, members);
    }

    /**
     * Prüft, ob ein Typ ein Union-Typ ist.
     *
     * @param type Typ
     * @return {@code true} bei {@code A | B}
     */
    static boolean isUnion(VJavaType type) {
        return prune(type) instanceof Con c && c.id().equals(UNION);
    }

    /**
     * Optionaler Typ {@code T?}; ein bereits optionaler Typ wird nicht doppelt verpackt.
     *
     * @param inner nicht-nullbarer Typ
     * @return {@code inner?}
     */
    static Con nullable(VJavaType inner) {
        VJavaType t = prune(inner);
        if (t instanceof Con c && c.id().equals(NULLABLE)) {
            return c;
        }
        return new Con(NULLABLE, NULLABLE, List.of(inner));
    }

    /**
     * Prüft, ob ein Typ ein optionaler Typ {@code T?} ist.
     *
     * @param type Typ
     * @return {@code true} bei {@code T?}
     */
    static boolean isNullable(VJavaType type) {
        return prune(type) instanceof Con c && c.id().equals(NULLABLE);
    }

    /**
     * Listentyp {@code List[T]}.
     *
     * @param element Elementtyp
     * @return Listentyp
     */
    static Con list(VJavaType element) {
        return new Con(LIST, LIST, List.of(element));
    }

    /**
     * Tupeltyp {@code (A, B, ...)}.
     *
     * @param items Komponententypen (mindestens zwei)
     * @return Tupeltyp
     */
    static Con tuple(List<VJavaType> items) {
        return new Con(TUPLE + items.size(), TUPLE, items);
    }

    /**
     * Erzeugt {@code Async[T]}.
     *
     * @param result Ergebnistyp
     * @return Typ
     */
    static Con async(VJavaType result) {
        return new Con(ASYNC, ASYNC, List.of(result));
    }

    /**
     * Typkonstruktor-Anwendung.
     *
     * @param id          eindeutiger Name (bei ADTs {@code modul.Name})
     * @param displayName Anzeigename
     * @param args        Typargumente
     */
    record Con(String id, String displayName, List<VJavaType> args) implements VJavaType {
        /**
         * Kopiert die Argumente.
         *
         * @param id          eindeutiger Name
         * @param displayName Anzeigename
         * @param args        Typargumente
         */
        public Con {
            args = List.copyOf(args);
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Con c && c.id.equals(id) && c.args.equals(args);
        }

        @Override
        public int hashCode() {
            return id.hashCode() * 31 + args.hashCode();
        }

        @Override
        public String toString() {
            return show(this);
        }
    }

    /**
     * Funktionstyp.
     *
     * @param params Parametertypen
     * @param result Ergebnistyp
     */
    record Fun(List<VJavaType> params, VJavaType result) implements VJavaType {
        /**
         * Kopiert die Parameter.
         *
         * @param params Parametertypen
         * @param result Ergebnistyp
         */
        public Fun {
            params = List.copyOf(params);
        }

        @Override
        public String toString() {
            return show(this);
        }
    }

    /** Operator-Einschränkung einer Typvariablen (leichtgewichtige Typklassen). */
    enum Constraint {
        /** Keine Einschränkung. */
        NONE,
        /** Vergleichbar mit {@code < <= > >=}: Int, Float, String. */
        ORDERED,
        /** Addierbar mit {@code +}: Int, Float, String. */
        ADDABLE,
        /** Numerisch ({@code - * / %}): Int, Float. */
        NUMERIC;

        /**
         * Prüft, ob ein konkreter Typ die Einschränkung erfüllt.
         *
         * @param con konkreter Typ
         * @return {@code true}, wenn erlaubt
         */
        public boolean admits(Con con) {
            return switch (this) {
                case NONE -> true;
                case ORDERED, ADDABLE -> con.equals(INT) || con.equals(FLOAT) || con.equals(STRING);
                case NUMERIC -> con.equals(INT) || con.equals(FLOAT);
            };
        }

        /**
         * Kombiniert zwei Einschränkungen zur stärkeren.
         *
         * @param other andere Einschränkung
         * @return stärkere Einschränkung
         */
        public Constraint merge(Constraint other) {
            return ordinal() >= other.ordinal() ? this : other;
        }
    }

    /** Veränderliche Typvariable (Union-Find über {@link #instance()}). */
    final class Var implements VJavaType {
        private final int id;
        private int level;
        private VJavaType instance;
        private Constraint constraint;
        private final List<String> bounds = new ArrayList<>();

        /**
         * Erzeugt eine Typvariable.
         *
         * @param id         eindeutige Nummer
         * @param level      Let-Ebene für die Generalisierung
         * @param constraint Operator-Einschränkung
         */
        public Var(int id, int level, Constraint constraint) {
            this.id = id;
            this.level = level;
            this.constraint = constraint;
        }

        /**
         * Liefert die Nummer.
         *
         * @return Nummer
         */
        public int id() {
            return id;
        }

        /**
         * Liefert die Let-Ebene.
         *
         * @return Ebene
         */
        public int level() {
            return level;
        }

        /**
         * Setzt die Let-Ebene.
         *
         * @param level Ebene
         */
        public void setLevel(int level) {
            this.level = level;
        }

        /**
         * Liefert den gebundenen Typ oder {@code null}.
         *
         * @return Instanz
         */
        public VJavaType instance() {
            return instance;
        }

        /**
         * Bindet die Variable.
         *
         * @param instance Typ
         */
        public void bind(VJavaType instance) {
            this.instance = instance;
        }

        /**
         * Liefert die Einschränkung.
         *
         * @return Einschränkung
         */
        public Constraint constraint() {
            return constraint;
        }

        /**
         * Liefert die Trait-Schranken (Trait-Kennungen), die jede Instanziierung erfüllen muss.
         *
         * @return unveränderliche Sicht auf die Schranken
         */
        public List<String> bounds() {
            return Collections.unmodifiableList(bounds);
        }

        /**
         * Fügt eine Trait-Schranke hinzu (Duplikate werden ignoriert).
         *
         * @param traitId Trait-Kennung
         */
        public void addBound(String traitId) {
            if (!bounds.contains(traitId)) {
                bounds.add(traitId);
            }
        }

        /**
         * Setzt die Einschränkung.
         *
         * @param constraint Einschränkung
         */
        public void setConstraint(Constraint constraint) {
            this.constraint = constraint;
        }

        @Override
        public String toString() {
            return show(this);
        }
    }

    /**
     * Polymorphes Typschema {@code ∀ vars. body}.
     *
     * @param quantified quantifizierte Variablen
     * @param body       Typrumpf
     */
    record Scheme(List<Var> quantified, VJavaType body) {
        /**
         * Kopiert die Variablen.
         *
         * @param quantified Variablen
         * @param body       Rumpf
         */
        public Scheme {
            quantified = List.copyOf(quantified);
        }

        /**
         * Erzeugt ein monomorphes Schema.
         *
         * @param type Typ
         * @return Schema ohne Quantoren
         */
        public static Scheme mono(VJavaType type) {
            return new Scheme(List.of(), type);
        }

        @Override
        public String toString() {
            return show(body);
        }
    }

    /**
     * Folgt gebundenen Typvariablen bis zum Repräsentanten.
     *
     * @param type Typ
     * @return Repräsentant
     */
    static VJavaType prune(VJavaType type) {
        VJavaType t = type;
        while (t instanceof Var v && v.instance() != null) {
            t = v.instance();
        }
        return t;
    }

    /**
     * Wendet alle Bindungen tief an.
     *
     * @param type Typ
     * @return vollständig aufgelöster Typ
     */
    static VJavaType resolve(VJavaType type) {
        VJavaType t = prune(type);
        if (t instanceof Con c) {
            if (c.args().isEmpty()) {
                return c;
            }
            List<VJavaType> args = new ArrayList<>();
            for (VJavaType a : c.args()) {
                args.add(resolve(a));
            }
            return new Con(c.id(), c.displayName(), args);
        }
        if (t instanceof Fun f) {
            List<VJavaType> ps = new ArrayList<>();
            for (VJavaType p : f.params()) {
                ps.add(resolve(p));
            }
            return new Fun(ps, resolve(f.result()));
        }
        return t;
    }

    /**
     * Formatiert einen Typ lesbar; freie Variablen werden in Auftrittsreihenfolge {@code a, b, c …} benannt.
     *
     * @param type Typ
     * @return Darstellung, z. B. {@code ((a) -> b, (c) -> a) -> (c) -> b}
     */
    static String show(VJavaType type) {
        StringBuilder sb = new StringBuilder();
        appendType(sb, type, new IdentityHashMap<>());
        return sb.toString();
    }

    private static void appendType(StringBuilder sb, VJavaType type, Map<Var, String> names) {
        VJavaType t = prune(type);
        if (t instanceof Var v) {
            String n = names.get(v);
            if (n == null) {
                int i = names.size();
                n = i < 26 ? String.valueOf((char) ('a' + i)) : "t" + i;
                names.put(v, n);
            }
            sb.append(n);
        } else if (t instanceof Con c && c.id().equals(NULLABLE)) {
            boolean paren = isUnion(c.args().get(0));
            sb.append(paren ? "(" : "");
            appendType(sb, c.args().get(0), names);
            sb.append(paren ? ")?" : "?");
        } else if (t instanceof Con c && c.id().equals(UNION)) {
            for (int i = 0; i < c.args().size(); i++) {
                sb.append(i > 0 ? " | " : "");
                appendType(sb, c.args().get(i), names);
            }
        } else if (t instanceof Con c && c.id().startsWith(TUPLE) && c.displayName().equals(TUPLE)) {
            sb.append('(');
            for (int i = 0; i < c.args().size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                appendType(sb, c.args().get(i), names);
            }
            sb.append(')');
        } else if (t instanceof Con c) {
            sb.append(c.displayName());
            if (!c.args().isEmpty()) {
                sb.append('[');
                for (int i = 0; i < c.args().size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    appendType(sb, c.args().get(i), names);
                }
                sb.append(']');
            }
        } else if (t instanceof Fun f) {
            sb.append('(');
            for (int i = 0; i < f.params().size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                appendType(sb, f.params().get(i), names);
            }
            sb.append(") -> ");
            appendType(sb, f.result(), names);
        }
    }
}
