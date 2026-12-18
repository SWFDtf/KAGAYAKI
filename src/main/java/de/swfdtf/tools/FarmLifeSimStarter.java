package de.swfdtf.tools;

import de.swfdtf.gameplay.FarmSimClock;
import de.swfdtf.gameplay.FarmingTickSubsystem;
import de.swfdtf.gameplay.Wallet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Spielkern des Starter-Templates {@code FARMING_LIFE_SIM} ({@code #3040}): ein Dorf-Grundstück mit 24
 * bewirtschaftbaren Bodenfeldern, drei Saatgutsorten, einer Gießkanne (Ausdauerkosten je Feld, über
 * {@link FarmSimClock}) und einer Versandkiste, die geerntete Pflanzen am Tagesende zu Gold verkauft.
 *
 * <p>Die Klasse kapselt nur die Simulation. Die Pflanzen-Zeiten stammen aus {@link FarmingTickSubsystem#CROPS},
 * die Wachstums- und Gießlogik aus {@link FarmSimClock}; Verkaufserlöse laufen über {@link Wallet}.</p>
 */
public final class FarmLifeSimStarter {

    /** Anzahl bewirtschaftbarer Bodenfelder. */
    public static final int PLOT_COUNT = 24;

    /** Währung der Verkaufserlöse. */
    public static final String CURRENCY = "gold";

    /** Verkaufspreis je Ernte-Einheit der drei Saatgutsorten. */
    public static final Map<String, Long> SELL_PRICES = Map.of("turnip", 5L, "potato", 8L, "pumpkin", 20L);

    /** Höchstzahl an Gießvorgängen je Tag (Ausdauer geteilt durch Gießkosten). */
    public static final int MAX_WATERINGS_PER_DAY = FarmSimClock.MAX_STAMINA / FarmSimClock.WATER_COST;

    private final FarmSimClock clock;
    private final Wallet wallet = new Wallet();
    private final String[] seeds = new String[PLOT_COUNT];
    private final boolean[] harvested = new boolean[PLOT_COUNT];
    private final List<String> shippingBox = new ArrayList<>();
    private int completedDays;

    /** Erzeugt ein Grundstück am ersten Tag ohne Regen. */
    public FarmLifeSimStarter() {
        this.clock = new FarmSimClock(PLOT_COUNT, day -> false);
    }

    /**
     * Pflanzt eine Saatgutsorte auf einem leeren Feld.
     *
     * @param plot Feldindex ({@code 0..23})
     * @param seed Saatgutsorte aus {@link FarmingTickSubsystem#CROPS}
     * @return {@code true}, wenn gepflanzt
     * @throws IllegalArgumentException bei unbekannter Saatgutsorte oder ungültigem Feld
     */
    public boolean plant(int plot, String seed) {
        Objects.requireNonNull(seed, "seed");
        Integer ripeAfterDays = FarmingTickSubsystem.CROPS.get(seed);
        if (ripeAfterDays == null) {
            throw new IllegalArgumentException("unbekannte Saatgutsorte: " + seed);
        }
        if (!clock.plant(plot, ripeAfterDays)) {
            return false;
        }
        seeds[plot] = seed;
        return true;
    }

    /**
     * Gießt ein bepflanztes Feld mit der Gießkanne für den laufenden Tag.
     *
     * @param plot Feldindex
     * @return {@code true}, wenn bewässert
     */
    public boolean water(int plot) {
        return clock.water(plot);
    }

    /** Beendet den Tag: Wachstum und Verdunstung laufen, der nächste Tag beginnt mit voller Ausdauer. */
    public void endDay() {
        clock.sleepNextDay();
        completedDays++;
    }

    /**
     * Erntet alle reifen, noch nicht geernteten Felder in die Versandkiste.
     *
     * @return Anzahl der neu geernteten Felder
     */
    public int harvestRipe() {
        int count = 0;
        for (int plot = 0; plot < PLOT_COUNT; plot++) {
            if (!harvested[plot] && clock.isRipe(plot)) {
                harvested[plot] = true;
                shippingBox.add(seeds[plot]);
                count++;
            }
        }
        return count;
    }

    /**
     * Verkauft den Inhalt der Versandkiste zu {@link #SELL_PRICES} und leert sie.
     *
     * @return erzielter Erlös in {@link #CURRENCY}
     */
    public long shipBox() {
        long revenue = 0;
        for (String crop : shippingBox) {
            revenue += SELL_PRICES.get(crop);
        }
        wallet.credit(CURRENCY, revenue);
        shippingBox.clear();
        return revenue;
    }

    /**
     * Liefert den aktuellen Spieltag (ab 1).
     *
     * @return Spieltag
     */
    public int day() {
        return clock.day();
    }

    /**
     * Liefert die Anzahl abgeschlossener Tage.
     *
     * @return beendete Tage
     */
    public int completedDays() {
        return completedDays;
    }

    /**
     * Liefert, ob ein Feld reif ist.
     *
     * @param plot Feldindex
     * @return {@code true}, wenn reif
     */
    public boolean isRipe(int plot) {
        return clock.isRipe(plot);
    }

    /**
     * Liefert den Wachstumsstand eines Feldes.
     *
     * @param plot Feldindex
     * @return Wachstumsstufe
     */
    public int growth(int plot) {
        return clock.growth(plot);
    }

    /**
     * Liefert das Goldguthaben.
     *
     * @return Guthaben in {@link #CURRENCY}
     */
    public long balance() {
        return wallet.balance(CURRENCY);
    }
}
