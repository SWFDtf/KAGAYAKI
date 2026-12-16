package de.swfdtf.narrative;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Cooldown- und Anti-Repetition-LRU für die Bark-Datenbank ({@code #4240}): sperrt kürzlich gespielte Zeilen je
 * Sprecher und Kategorie zeit- und szenenbasiert.
 *
 * <p>Eine Bark-ID bleibt gesperrt, solange seit dem Abspielen weniger als {@code cooldownMillis} vergangen
 * <em>oder</em> weniger als {@code cooldownScenes} Szenenwechsel erfolgt sind. Sind alle passenden Zeilen gesperrt,
 * wird keine gewählt. Je Sprecher und Kategorie werden höchstens {@code capacity} IDs gemerkt; bei Überlauf fällt die
 * am längsten nicht gespielte heraus (die zuletzt gespielte bleibt immer gesperrt). Nicht threadsicher.</p>
 */
public final class BarkCooldownFilter {

    private record Key(CharacterId speaker, String category) {
    }

    private record Played(long millis, long scene) {
    }

    private final long cooldownMillis;
    private final int cooldownScenes;
    private final int capacity;
    private final Map<Key, LinkedHashMap<String, Played>> history = new HashMap<>();
    private long scene;

    /**
     * Erzeugt einen Filter.
     *
     * @param cooldownMillis Sperrzeit in Millisekunden ({@code ≥ 0})
     * @param cooldownScenes Sperre in Szenenwechseln ({@code ≥ 0})
     * @param capacity       gemerkte IDs je Sprecher und Kategorie ({@code ≥ 1})
     */
    public BarkCooldownFilter(long cooldownMillis, int cooldownScenes, int capacity) {
        if (cooldownMillis < 0 || cooldownScenes < 0 || capacity < 1) {
            throw new IllegalArgumentException("ungültige Cooldown-Parameter");
        }
        this.cooldownMillis = cooldownMillis;
        this.cooldownScenes = cooldownScenes;
        this.capacity = capacity;
    }

    /** Meldet einen Szenenwechsel. */
    public void advanceScene() {
        scene++;
    }

    /**
     * Prüft, ob eine Bark-ID für Sprecher und Kategorie gesperrt ist.
     *
     * @param speaker   Sprecher
     * @param category  Kategorie
     * @param barkId    Regel-ID
     * @param nowMillis aktuelle Spielzeit
     * @return {@code true}, falls gesperrt
     */
    public boolean isLocked(CharacterId speaker, String category, String barkId, long nowMillis) {
        LinkedHashMap<String, Played> played = history.get(new Key(speaker, category));
        Played last = played == null ? null : played.get(barkId);
        return last != null && (nowMillis - last.millis() < cooldownMillis || scene - last.scene() < cooldownScenes);
    }

    /**
     * Wählt die beste nicht gesperrte Zeile aus der Datenbank und merkt sie als gespielt.
     *
     * @param engine    Bark-Datenbank
     * @param context   Abfragekontext
     * @param speaker   Sprecher
     * @param category  Kategorie
     * @param nowMillis aktuelle Spielzeit
     * @return Treffer oder leer, falls keine Regel passt oder alle gesperrt sind
     */
    public Optional<BarkQueryEngine.BarkMatch> select(BarkQueryEngine engine, BarkContext context,
                                                      CharacterId speaker, String category, long nowMillis) {
        Objects.requireNonNull(speaker, "speaker");
        Objects.requireNonNull(category, "category");
        Optional<BarkQueryEngine.BarkMatch> match =
                engine.query(context, rule -> !isLocked(speaker, category, rule.id(), nowMillis));
        match.ifPresent(m -> record(speaker, category, m.rule().id(), nowMillis));
        return match;
    }

    private void record(CharacterId speaker, String category, String barkId, long nowMillis) {
        LinkedHashMap<String, Played> played =
                history.computeIfAbsent(new Key(speaker, category), k -> new LinkedHashMap<>());
        played.remove(barkId);
        played.put(barkId, new Played(nowMillis, scene));
        if (played.size() > capacity) {
            played.remove(played.keySet().iterator().next());
        }
    }
}
