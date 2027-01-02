package de.swfdtf.ai;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Kritische Rollen mit Ersatzleuten ({@code #4476}): Fällt der Inhaber aus, übernimmt ab dem nächsten Tag der erste
 * verfügbare Ersatz samt Tagesplan der Rolle.
 */
public final class RoleRoster {

    private record Role(DailySchedule schedule, List<Integer> candidates) {
    }

    private final Map<String, Role> roles = new LinkedHashMap<>();
    private final Map<String, Integer> onDuty = new HashMap<>();
    private final Set<Integer> unavailable = new HashSet<>();

    /** Leerer Dienstplan. */
    public RoleRoster() {
    }

    /**
     * Legt eine Rolle an.
     *
     * @param role       Name
     * @param schedule   Tagesplan der Rolle
     * @param candidates Inhaber zuerst, dann Ersatzleute
     */
    public void define(String role, DailySchedule schedule, List<Integer> candidates) {
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("a role needs at least one candidate");
        }
        roles.put(role, new Role(schedule, List.copyOf(candidates)));
        onDuty.put(role, candidates.get(0));
    }

    /**
     * Meldet einen NPC als ausgefallen oder wieder da.
     *
     * @param npc       Kennung
     * @param available verfügbar
     */
    public void setAvailable(int npc, boolean available) {
        if (available) {
            unavailable.remove(npc);
        } else {
            unavailable.add(npc);
        }
    }

    /** Besetzt zu Tagesbeginn alle Rollen neu; niemand hat zwei. */
    public void startDay() {
        onDuty.clear();
        Set<Integer> busy = new HashSet<>();
        for (Map.Entry<String, Role> e : roles.entrySet()) {
            for (int npc : e.getValue().candidates()) {
                if (!unavailable.contains(npc) && busy.add(npc)) {
                    onDuty.put(e.getKey(), npc);
                    break;
                }
            }
        }
    }

    /**
     * Wer die Rolle heute ausfüllt.
     *
     * @param role Name
     * @return Kennung, leer wenn niemand kann
     */
    public Optional<Integer> holder(String role) {
        return Optional.ofNullable(onDuty.get(role));
    }

    /**
     * Tagesplan, dem ein NPC heute durch seine Rolle folgt.
     *
     * @param npc Kennung
     * @return Plan
     */
    public Optional<DailySchedule> scheduleOf(int npc) {
        return onDuty.entrySet().stream().filter(e -> e.getValue() == npc)
                .map(e -> roles.get(e.getKey()).schedule()).findFirst();
    }
}
