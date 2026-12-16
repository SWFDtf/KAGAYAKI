package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Kontextsensitive Bark-Query-Engine ({@code #4224}): priorisierte Regel-Datenbank für Ambient- und Bark-Zeilen mit
 * Best-Match-Scoring über Ort, Wetter, Tageszeit, Gruppenkonstellation und Story-Flags.
 *
 * <p>Da der Score einer Regel nur von ihren eigenen Kriterien abhängt ({@link BarkRule#score()}), werden Regeln je
 * Ort (plus ein Bucket für ortsunabhängige Regeln) absteigend nach Score vorsortiert. Eine Abfrage läuft beide
 * Buckets im Reißverschlussverfahren ab und liefert die erste passende Regel — das ist garantiert der beste Treffer
 * (Gleichstand: frühere Registrierung gewinnt). Gruppen- und Flag-Bedingungen sind interne Bitmasken
 * ({@code long[]}), Wetter ist eine interne Ganzzahl; die Prüfung je Regel ist damit eine Handvoll Wortvergleiche.</p>
 */
public final class BarkQueryEngine {

    /**
     * Treffer einer Abfrage.
     *
     * @param rule  beste passende Regel
     * @param score deren Score
     */
    public record BarkMatch(BarkRule rule, long score) {
    }

    private static final Comparator<Compiled> ORDER = Comparator
            .comparingLong((Compiled c) -> -c.score)
            .thenComparingInt(c -> c.order);
    private static final Compiled[] EMPTY = new Compiled[0];

    private static final class Compiled {
        private final BarkRule rule;
        private final long score;
        private final int order;
        private final int weather;
        private final long[] required;
        private final long[] forbidden;

        private Compiled(BarkRule rule, int order, int weather, long[] required, long[] forbidden) {
            this.rule = rule;
            this.score = rule.score();
            this.order = order;
            this.weather = weather;
            this.required = required;
            this.forbidden = forbidden;
        }
    }

    private final Map<String, Integer> symbols = new HashMap<>();
    private final Map<String, Integer> weathers = new HashMap<>();
    private final Map<String, List<Compiled>> buckets = new HashMap<>();
    private final List<Compiled> wildcard = new ArrayList<>();
    private final Map<String, Compiled[]> sortedBuckets = new HashMap<>();
    private final Map<String, BarkRule> byId = new HashMap<>();
    private final Map<String, Integer> orderById = new HashMap<>();
    private Compiled[] sortedWildcard = EMPTY;
    private boolean dirty;

    /** Erzeugt eine leere Engine. */
    public BarkQueryEngine() {
    }

    /**
     * Registriert eine Regel.
     *
     * @param rule Regel mit eindeutiger ID
     * @throws IllegalArgumentException bei doppelter ID
     */
    public void register(BarkRule rule) {
        Objects.requireNonNull(rule, "rule");
        if (byId.putIfAbsent(rule.id(), rule) != null) {
            throw new IllegalArgumentException("doppelte Bark-Regel: " + rule.id());
        }
        orderById.put(rule.id(), byId.size());
        int weather = rule.weather() == null ? -1 : weathers.computeIfAbsent(rule.weather(), w -> weathers.size());
        List<Integer> req = new ArrayList<>();
        rule.requiredParty().stream().sorted().forEach(p -> req.add(symbol("p:" + p)));
        rule.requiredFlags().stream().sorted().forEach(f -> req.add(symbol("f:" + f)));
        List<Integer> forb = new ArrayList<>();
        rule.forbiddenFlags().stream().sorted().forEach(f -> forb.add(symbol("f:" + f)));
        Compiled compiled = new Compiled(rule, byId.size(), weather, mask(req), mask(forb));
        if (rule.location() == null) {
            wildcard.add(compiled);
        } else {
            buckets.computeIfAbsent(rule.location(), l -> new ArrayList<>()).add(compiled);
        }
        dirty = true;
    }

    /**
     * Liefert die Anzahl registrierter Regeln.
     *
     * @return Regelanzahl
     */
    public int size() {
        return byId.size();
    }

    /**
     * Sucht die beste passende Regel.
     *
     * @param ctx Abfragekontext
     * @return bester Treffer oder leer
     */
    public Optional<BarkMatch> query(BarkContext ctx) {
        return query(ctx, rule -> true);
    }

    /**
     * Sucht die beste passende Regel, die zusätzlich {@code accept} erfüllt (z. B. Cooldown-Filter).
     *
     * @param ctx    Abfragekontext
     * @param accept zusätzliche Bedingung
     * @return bester Treffer oder leer
     */
    public Optional<BarkMatch> query(BarkContext ctx, Predicate<BarkRule> accept) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(accept, "accept");
        if (dirty) {
            rebuild();
        }
        long[] present = new long[(symbols.size() + 63) >>> 6];
        for (String p : ctx.party()) {
            set(present, symbols.get("p:" + p));
        }
        for (String f : ctx.flags()) {
            set(present, symbols.get("f:" + f));
        }
        Integer weatherId = weathers.get(ctx.weather());
        int weather = weatherId == null ? -2 : weatherId;
        Compiled[] local = sortedBuckets.getOrDefault(ctx.location(), EMPTY);
        Compiled[] any = sortedWildcard;
        int i = 0;
        int j = 0;
        while (i < local.length || j < any.length) {
            Compiled next;
            if (j >= any.length || (i < local.length && ORDER.compare(local[i], any[j]) <= 0)) {
                next = local[i++];
            } else {
                next = any[j++];
            }
            if (matches(next, weather, ctx.minuteOfDay(), present) && accept.test(next.rule)) {
                return Optional.of(new BarkMatch(next.rule, next.score));
            }
        }
        return Optional.empty();
    }

    /**
     * Referenz-Abfrage per linearem Durchlauf aller Regeln (für Tests und Validierung).
     *
     * @param ctx Abfragekontext
     * @return bester Treffer oder leer
     */
    public Optional<BarkMatch> queryLinear(BarkContext ctx) {
        BarkRule best = null;
        for (BarkRule rule : byId.values()) {
            if (matchesPlain(rule, ctx) && (best == null || rule.score() > best.score()
                    || (rule.score() == best.score() && orderOf(rule) < orderOf(best)))) {
                best = rule;
            }
        }
        return best == null ? Optional.empty() : Optional.of(new BarkMatch(best, best.score()));
    }

    private int orderOf(BarkRule rule) {
        return orderById.get(rule.id());
    }

    private static boolean matchesPlain(BarkRule rule, BarkContext ctx) {
        return (rule.location() == null || rule.location().equals(ctx.location()))
                && (rule.weather() == null || rule.weather().equals(ctx.weather()))
                && rule.timeMatches(ctx.minuteOfDay())
                && ctx.party().containsAll(rule.requiredParty())
                && ctx.flags().containsAll(rule.requiredFlags())
                && disjoint(ctx.flags(), rule.forbiddenFlags());
    }

    private static boolean disjoint(Set<String> a, Set<String> b) {
        for (String s : b) {
            if (a.contains(s)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matches(Compiled c, int weather, int minute, long[] present) {
        if (c.weather >= 0 && c.weather != weather) {
            return false;
        }
        if (!c.rule.timeMatches(minute)) {
            return false;
        }
        long[] req = c.required;
        for (int w = 0; w < req.length; w++) {
            long have = w < present.length ? present[w] : 0L;
            if ((req[w] & ~have) != 0L) {
                return false;
            }
        }
        long[] forb = c.forbidden;
        for (int w = 0; w < forb.length && w < present.length; w++) {
            if ((forb[w] & present[w]) != 0L) {
                return false;
            }
        }
        return true;
    }

    private void rebuild() {
        sortedBuckets.clear();
        for (Map.Entry<String, List<Compiled>> e : buckets.entrySet()) {
            Compiled[] arr = e.getValue().toArray(EMPTY);
            Arrays.sort(arr, ORDER);
            sortedBuckets.put(e.getKey(), arr);
        }
        sortedWildcard = wildcard.toArray(EMPTY);
        Arrays.sort(sortedWildcard, ORDER);
        dirty = false;
    }

    private int symbol(String name) {
        return symbols.computeIfAbsent(name, n -> symbols.size());
    }

    private static long[] mask(List<Integer> bits) {
        int max = -1;
        for (int b : bits) {
            max = Math.max(max, b);
        }
        long[] m = new long[(max + 64) >>> 6];
        for (int b : bits) {
            set(m, b);
        }
        return m;
    }

    private static void set(long[] mask, Integer bit) {
        if (bit != null && (bit >>> 6) < mask.length) {
            mask[bit >>> 6] |= 1L << (bit & 63);
        }
    }
}
