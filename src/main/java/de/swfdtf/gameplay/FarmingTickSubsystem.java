package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

/**
 * Farming-Tick-Modul ({@code #3024}, DSL-Modul {@code farming}): Beete mit Wachstumsstufen, Bewässerung und
 * Tageswechsel alle {@link #TICKS_PER_DAY} Ticks. Gegossene Pflanzen wachsen beim Tageswechsel um eine Stufe,
 * trockene welken nach zwei Tagen. Befehle: {@code plant <beet> <saat>}, {@code water <beet>},
 * {@code harvest <beet>}.
 */
public final class FarmingTickSubsystem extends AbstractGenreSubsystem {

    /** Ticks pro Spieltag. */
    public static final int TICKS_PER_DAY = 60;
    /** Anzahl Beete. */
    public static final int PLOTS = 6;
    /** Saatgut → Tage bis zur Reife. */
    public static final Map<String, Integer> CROPS = Map.of("turnip", 3, "potato", 4, "pumpkin", 6);

    private final String[] crop = new String[PLOTS];
    private final int[] growth = new int[PLOTS];
    private final int[] dryDays = new int[PLOTS];
    private final boolean[] watered = new boolean[PLOTS];
    private int day;
    private int harvested;
    private int withered;

    /** Erzeugt das Modul. */
    public FarmingTickSubsystem() {
        super("farming", "farming");
    }

    @Override
    protected void onInitialize() {
        Arrays.fill(crop, null);
        Arrays.fill(growth, 0);
        Arrays.fill(dryDays, 0);
        Arrays.fill(watered, false);
        day = 1;
        harvested = 0;
        withered = 0;
    }

    @Override
    protected void onTick() {
        if (ticks() % TICKS_PER_DAY != 0) {
            return;
        }
        day++;
        boolean rain = random().nextInt(5) == 0;
        for (int i = 0; i < PLOTS; i++) {
            if (crop[i] == null) {
                continue;
            }
            if (watered[i] || rain) {
                growth[i] = Math.min(CROPS.get(crop[i]), growth[i] + 1);
                dryDays[i] = 0;
            } else if (++dryDays[i] >= 2) {
                crop[i] = null;
                growth[i] = 0;
                dryDays[i] = 0;
                withered++;
            }
            watered[i] = false;
        }
    }

    @Override
    protected String onExecute(String command, List<String> args) {
        int plot = intArg(args, 0);
        if (plot < 0 || plot >= PLOTS) {
            return "rejected:no_plot";
        }
        switch (command) {
            case "plant" -> {
                String seed = stringArg(args, 1);
                if (crop[plot] != null || !CROPS.containsKey(seed)) {
                    return "rejected:occupied";
                }
                crop[plot] = seed;
                growth[plot] = 0;
                return "ok";
            }
            case "water" -> {
                if (crop[plot] == null) {
                    return "rejected:empty";
                }
                watered[plot] = true;
                return "ok";
            }
            case "harvest" -> {
                if (!isRipe(plot)) {
                    return "rejected:not_ripe";
                }
                crop[plot] = null;
                growth[plot] = 0;
                harvested++;
                return "ok";
            }
            default -> throw new IllegalArgumentException("Unbekannter farming-Befehl: " + command);
        }
    }

    @Override
    protected List<List<String>> onSuggest() {
        List<List<String>> out = new ArrayList<>();
        for (int i = 0; i < PLOTS; i++) {
            String p = Integer.toString(i);
            if (crop[i] == null) {
                out.add(List.of("plant", p, i % 2 == 0 ? "turnip" : "potato"));
            } else if (isRipe(i)) {
                out.add(List.of("harvest", p));
            } else if (!watered[i]) {
                out.add(List.of("water", p));
            }
        }
        return out;
    }

    @Override
    protected void writeSnapshot(SortedMap<String, String> out) {
        out.put("day", Integer.toString(day));
        out.put("harvested", Integer.toString(harvested));
        out.put("withered", Integer.toString(withered));
        for (int i = 0; i < PLOTS; i++) {
            out.put("plot." + i, crop[i] == null ? "-" : crop[i] + ":" + growth[i] + (watered[i] ? "w" : ""));
        }
    }

    /**
     * Liefert den aktuellen Spieltag.
     *
     * @return Tag (ab 1)
     */
    public int day() {
        return day;
    }

    /**
     * Liefert die Anzahl geernteter Pflanzen.
     *
     * @return Ernten
     */
    public int harvested() {
        return harvested;
    }

    private boolean isRipe(int plot) {
        return crop[plot] != null && growth[plot] >= CROPS.get(crop[plot]);
    }
}
