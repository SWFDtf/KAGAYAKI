package de.swfdtf.state;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Registry deklarativer Konfliktregeln je Variable ({@code #2236}).
 *
 * <p>Regeln werden direkt ({@link #register}), über {@link MergePolicy}-annotierte Java-Felder
 * ({@link #registerAnnotated}) oder aus vJava-Quelltext ({@link #registerFromVJava}) registriert, z. B.
 * {@code @MergePolicy(SET_UNION) default entdeckte_cgs = []}. Variablennamen werden ohne führendes {@code $}
 * gespeichert. {@link #merge} führt einen feldweisen Drei-Wege-Merge aus: Nicht-Konflikte wie im
 * {@link ThreeWayMergeEngine}; echte Konflikte nach der registrierten Regel, Felder ohne Regel nach den
 * Standardregeln des {@link ThreeWayMergeEngine}. {@link FieldMergePolicy#PROMPT_USER}-Konflikte bleiben
 * unaufgelöst und werden in {@link PolicyMerge#promptConflicts()} gemeldet.</p>
 */
public final class FieldMergePolicyRegistry {

    private static final Object ABSENT = new Object();
    private static final Pattern ANNOTATION = Pattern.compile("^\\s*@MergePolicy\\(\\s*([A-Za-z_]+)\\s*\\)\\s*(.*)$");
    private static final Pattern DECLARATION = Pattern.compile(
            "^\\s*(?:(?:default|define)\\s+)?\\$?([A-Za-z_][A-Za-z0-9_.]*)\\s*=.*$");

    private final Map<String, FieldMergePolicy> policies = new ConcurrentHashMap<>();
    private final ThreeWayMergeEngine fallback = new ThreeWayMergeEngine();

    /**
     * Eine Seite des Merges.
     *
     * @param state           Zustand
     * @param clock           Vektoruhr
     * @param timestampMillis Wanduhr-Zeitstempel (nur für {@link FieldMergePolicy#LWW} bei Nebenläufigkeit)
     */
    public record Side(Map<String, ?> state, VectorClock clock, long timestampMillis) {

        /**
         * Validiert die Seite.
         *
         * @param state           Zustand
         * @param clock           Vektoruhr
         * @param timestampMillis Zeitstempel
         */
        public Side {
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(clock, "clock");
        }
    }

    /**
     * Entscheidung für ein Konfliktfeld.
     *
     * @param key      Variablenname
     * @param policy   angewandte Regel ({@code null} = Standardregel des {@link ThreeWayMergeEngine})
     * @param value    Ergebniswert ({@code null}, wenn das Feld entfällt oder unaufgelöst ist)
     * @param resolved {@code false} bei {@link FieldMergePolicy#PROMPT_USER}
     */
    public record PolicyDecision(String key, FieldMergePolicy policy, Object value, boolean resolved) {
    }

    /**
     * Ergebnis eines Policy-Merges.
     *
     * @param state           zusammengeführter Zustand (sortiert); unaufgelöste Felder tragen vorläufig den
     *                        lokalen Wert
     * @param decisions       alle echten Konflikte samt Entscheidung
     * @param promptConflicts Felder mit unaufgelöstem {@link FieldMergePolicy#PROMPT_USER}-Konflikt
     */
    public record PolicyMerge(Map<String, Object> state, List<PolicyDecision> decisions,
                              List<String> promptConflicts) {

        /**
         * Kopiert die Listen.
         *
         * @param state           Zustand
         * @param decisions       Entscheidungen
         * @param promptConflicts unaufgelöste Felder
         */
        public PolicyMerge {
            state = Collections.unmodifiableMap(new TreeMap<>(state));
            decisions = List.copyOf(decisions);
            promptConflicts = List.copyOf(promptConflicts);
        }

        /**
         * Ob eine Nutzerentscheidung nötig ist.
         *
         * @return {@code true} bei mindestens einem {@code PROMPT_USER}-Konflikt
         */
        public boolean needsUser() {
            return !promptConflicts.isEmpty();
        }
    }

    /** Erzeugt eine leere Registry. */
    public FieldMergePolicyRegistry() {
    }

    /**
     * Registriert eine Regel für eine Variable.
     *
     * @param variable Variablenname (mit oder ohne {@code $})
     * @param policy   Regel
     * @return diese Registry
     */
    public FieldMergePolicyRegistry register(String variable, FieldMergePolicy policy) {
        policies.put(normalize(variable), Objects.requireNonNull(policy, "policy"));
        return this;
    }

    /**
     * Liefert die Regel einer Variable.
     *
     * @param variable Variablenname (mit oder ohne {@code $})
     * @return Regel, falls registriert
     */
    public Optional<FieldMergePolicy> policy(String variable) {
        return Optional.ofNullable(policies.get(normalize(variable)));
    }

    /**
     * Registriert alle {@link MergePolicy}-annotierten Felder einer Klasse (inklusive geerbter Felder).
     *
     * @param holder Klasse mit annotierten Feldern
     * @return diese Registry
     */
    public FieldMergePolicyRegistry registerAnnotated(Class<?> holder) {
        for (Class<?> c = holder; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                MergePolicy annotation = field.getAnnotation(MergePolicy.class);
                if (annotation != null) {
                    String name = annotation.variable().isEmpty() ? field.getName() : annotation.variable();
                    register(name, annotation.value());
                }
            }
        }
        return this;
    }

    /**
     * Liest {@code @MergePolicy(REGEL)}-Annotationen aus vJava-Quelltext. Die Annotation steht vor der
     * Deklaration in derselben oder der nächsten Code-Zeile ({@code default}/{@code define}/{@code $name =}).
     *
     * @param source vJava-Quelltext
     * @return Anzahl registrierter Regeln
     * @throws IllegalArgumentException bei unbekannter Regel oder Annotation ohne Deklaration
     */
    public int registerFromVJava(String source) {
        String[] lines = source.split("\\R", -1);
        FieldMergePolicy pending = null;
        int pendingLine = 0;
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Matcher annotation = ANNOTATION.matcher(line);
            if (annotation.matches()) {
                if (pending != null) {
                    throw new IllegalArgumentException("@MergePolicy ohne Deklaration in Zeile " + pendingLine);
                }
                pending = parsePolicy(annotation.group(1), i + 1);
                pendingLine = i + 1;
                line = annotation.group(2);
            }
            String trimmed = line.strip();
            if (pending == null || trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                continue;
            }
            Matcher declaration = DECLARATION.matcher(line);
            if (!declaration.matches()) {
                throw new IllegalArgumentException("@MergePolicy ohne Deklaration in Zeile " + pendingLine);
            }
            register(declaration.group(1), pending);
            pending = null;
            count++;
        }
        if (pending != null) {
            throw new IllegalArgumentException("@MergePolicy ohne Deklaration in Zeile " + pendingLine);
        }
        return count;
    }

    /**
     * Feldweiser Drei-Wege-Merge mit den registrierten Regeln.
     *
     * @param base   gemeinsamer Vorgängerzustand (LCA)
     * @param local  lokale Seite
     * @param remote entfernte Seite
     * @return Merge-Ergebnis
     */
    public PolicyMerge merge(Map<String, ?> base, Side local, Side remote) {
        ThreeWayMergeEngine.FieldMerge defaults = fallback.mergeFields(base, local.state(), remote.state(),
                local.clock(), remote.clock());
        Set<String> keys = new TreeSet<>(base.keySet());
        keys.addAll(local.state().keySet());
        keys.addAll(remote.state().keySet());
        VectorClock.Order order = local.clock().compare(remote.clock());
        Map<String, Object> merged = new TreeMap<>();
        List<PolicyDecision> decisions = new ArrayList<>();
        List<String> prompts = new ArrayList<>();
        for (String key : keys) {
            Object b = lookup(base, key);
            Object l = lookup(local.state(), key);
            Object r = lookup(remote.state(), key);
            Object result;
            if (Objects.deepEquals(l, r) || Objects.deepEquals(r, b)) {
                result = l;
            } else if (Objects.deepEquals(l, b)) {
                result = r;
            } else {
                FieldMergePolicy policy = policies.get(normalize(key));
                Object fallbackValue = defaults.state().containsKey(key) ? defaults.state().get(key) : ABSENT;
                boolean resolved = true;
                if (policy == null) {
                    result = fallbackValue;
                } else {
                    result = switch (policy) {
                        case LWW -> lastWriterWins(l, r, order, local.timestampMillis(), remote.timestampMillis(),
                                fallbackValue);
                        case MAX -> max(l, r, fallbackValue);
                        case SET_UNION -> union(l, r, fallbackValue);
                        case COUNTER_SUM -> counterSum(b, l, r, fallbackValue);
                        case PROMPT_USER -> l;
                    };
                    if (policy == FieldMergePolicy.PROMPT_USER) {
                        resolved = false;
                        prompts.add(key);
                    }
                }
                decisions.add(new PolicyDecision(key, policy, !resolved || result == ABSENT ? null : result,
                        resolved));
            }
            if (result != ABSENT) {
                merged.put(key, result);
            }
        }
        return new PolicyMerge(merged, decisions, prompts);
    }

    private static Object lastWriterWins(Object l, Object r, VectorClock.Order order, long lt, long rt,
                                         Object fallbackValue) {
        if (order == VectorClock.Order.AFTER) {
            return l;
        }
        if (order == VectorClock.Order.BEFORE) {
            return r;
        }
        if (lt != rt) {
            return lt > rt ? l : r;
        }
        return fallbackValue;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object max(Object l, Object r, Object fallbackValue) {
        if (l == ABSENT || l == null) {
            return r;
        }
        if (r == ABSENT || r == null) {
            return l;
        }
        if (l instanceof Number ln && r instanceof Number rn) {
            int cmp = isIntegral(ln) && isIntegral(rn) ? Long.compare(ln.longValue(), rn.longValue())
                    : Double.compare(ln.doubleValue(), rn.doubleValue());
            return cmp == 0 ? fallbackValue : cmp > 0 ? l : r;
        }
        if (l.getClass() == r.getClass() && l instanceof Comparable comparable) {
            return comparable.compareTo(r) >= 0 ? l : r;
        }
        return fallbackValue;
    }

    private static Object union(Object l, Object r, Object fallbackValue) {
        boolean lc = l instanceof Collection<?> || l == ABSENT || l == null;
        boolean rc = r instanceof Collection<?> || r == ABSENT || r == null;
        if (!lc || !rc) {
            return fallbackValue;
        }
        Set<Object> all = new LinkedHashSet<>();
        if (l instanceof Collection<?> c) {
            all.addAll(c);
        }
        if (r instanceof Collection<?> c) {
            all.addAll(c);
        }
        List<Object> sorted = new ArrayList<>(all);
        sorted.sort(Comparator.comparing(String::valueOf));
        if (l instanceof List<?> || r instanceof List<?>) {
            return List.copyOf(sorted);
        }
        return Collections.unmodifiableSet(new LinkedHashSet<>(sorted));
    }

    private static Object counterSum(Object b, Object l, Object r, Object fallbackValue) {
        Object base = b == ABSENT || b == null ? Integer.valueOf(0) : b;
        Object left = l == ABSENT || l == null ? base : l;
        Object right = r == ABSENT || r == null ? base : r;
        if (!(base instanceof Number bn) || !(left instanceof Number ln) || !(right instanceof Number rn)) {
            return fallbackValue;
        }
        if (isIntegral(bn) && isIntegral(ln) && isIntegral(rn)) {
            long sum = ln.longValue() + rn.longValue() - bn.longValue();
            boolean ints = !(ln instanceof Long) && !(rn instanceof Long) && !(bn instanceof Long);
            return ints && sum == (int) sum ? (Object) (int) sum : (Object) sum;
        }
        return ln.doubleValue() + rn.doubleValue() - bn.doubleValue();
    }

    private static boolean isIntegral(Number n) {
        return n instanceof Integer || n instanceof Long || n instanceof Short || n instanceof Byte;
    }

    private static Object lookup(Map<String, ?> map, String key) {
        return map.containsKey(key) ? map.get(key) : ABSENT;
    }

    private static FieldMergePolicy parsePolicy(String name, int line) {
        try {
            return FieldMergePolicy.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unbekannte MergePolicy '" + name + "' in Zeile " + line, e);
        }
    }

    private static String normalize(String variable) {
        String v = Objects.requireNonNull(variable, "variable").strip();
        return v.startsWith("$") ? v.substring(1) : v;
    }
}
