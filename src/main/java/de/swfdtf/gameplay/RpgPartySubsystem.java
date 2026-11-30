package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * RPG-Party-Modul ({@code #3024}, DSL-Modul {@code party}): Gruppe mit HP, Erfahrung und Stufenaufstieg sowie
 * Zufallsbegegnungen. Eine Begegnung ({@code encounter}) wird über mehrere Ticks rundenweise ausgewürfelt; Sieg
 * bringt Erfahrung, Niederlage heilt die Gruppe auf 1 HP. Befehle: {@code encounter}, {@code rest},
 * {@code flee}.
 */
public final class RpgPartySubsystem extends AbstractGenreSubsystem {

    private static final int XP_PER_LEVEL = 50;

    private static final class Member {
        private int level = 1;
        private int xp;
        private int hp;

        private int maxHp() {
            return 20 + 5 * (level - 1);
        }
    }

    private final Map<String, Member> party = new TreeMap<>();
    private int enemyHp;
    private int victories;
    private int defeats;

    /** Erzeugt das Modul. */
    public RpgPartySubsystem() {
        super("rpg_party", "party");
    }

    @Override
    protected void onInitialize() {
        party.clear();
        for (String name : List.of("hero", "mage", "rogue")) {
            Member m = new Member();
            m.hp = m.maxHp();
            party.put(name, m);
        }
        enemyHp = 0;
    }

    @Override
    protected void onTick() {
        if (enemyHp <= 0) {
            return;
        }
        for (Member m : party.values()) {
            if (m.hp > 0) {
                enemyHp -= 2 + m.level + random().nextInt(3);
            }
        }
        if (enemyHp <= 0) {
            victories++;
            for (Member m : party.values()) {
                if (m.hp > 0) {
                    m.xp += 20;
                    while (m.xp >= XP_PER_LEVEL) {
                        m.xp -= XP_PER_LEVEL;
                        m.level++;
                    }
                }
            }
            return;
        }
        List<Member> alive = party.values().stream().filter(m -> m.hp > 0).toList();
        Member target = alive.get(random().nextInt(alive.size()));
        target.hp = Math.max(0, target.hp - (3 + random().nextInt(4)));
        if (party.values().stream().allMatch(m -> m.hp == 0)) {
            defeats++;
            enemyHp = 0;
            party.values().forEach(m -> m.hp = 1);
        }
    }

    @Override
    protected String onExecute(String command, List<String> args) {
        switch (command) {
            case "encounter" -> {
                if (enemyHp > 0) {
                    return "rejected:in_battle";
                }
                int avgLevel = party.values().stream().mapToInt(m -> m.level).sum() / party.size();
                enemyHp = 15 + 8 * avgLevel + random().nextInt(10);
                return "ok";
            }
            case "rest" -> {
                if (enemyHp > 0) {
                    return "rejected:in_battle";
                }
                party.values().forEach(m -> m.hp = m.maxHp());
                return "ok";
            }
            case "flee" -> {
                if (enemyHp <= 0) {
                    return "rejected:no_battle";
                }
                enemyHp = 0;
                return "ok";
            }
            default -> throw new IllegalArgumentException("Unbekannter party-Befehl: " + command);
        }
    }

    @Override
    protected List<List<String>> onSuggest() {
        List<List<String>> out = new ArrayList<>();
        if (enemyHp > 0) {
            out.add(List.of("flee"));
        } else {
            out.add(List.of("encounter"));
            out.add(List.of("rest"));
        }
        return out;
    }

    @Override
    protected void writeSnapshot(SortedMap<String, String> out) {
        out.put("enemyHp", Integer.toString(enemyHp));
        out.put("victories", Integer.toString(victories));
        out.put("defeats", Integer.toString(defeats));
        party.forEach((name, m) -> out.put("member." + name, "L" + m.level + " xp=" + m.xp + " hp=" + m.hp));
    }

    /**
     * Liefert die Anzahl gewonnener Begegnungen.
     *
     * @return Siege
     */
    public int victories() {
        return victories;
    }
}
