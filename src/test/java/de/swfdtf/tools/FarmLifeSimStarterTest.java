package de.swfdtf.tools;

import de.swfdtf.gameplay.FarmingTickSubsystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für das Starter-Template {@code FARMING_LIFE_SIM} ({@code #3040}): 5 In-Game-Tage, gegossene
 * Pflanzen reifen, Verkaufserlöse werden gutgeschrieben; eine ungegossene Kontrollgruppe reift nicht.
 */
class FarmLifeSimStarterTest {

    private static final int WATERED_TURNIP_END = 10;
    private static final int WATERED_END = 20;

    @Test
    void grundstueckHat24FelderUndDreiSaatgutsorten() {
        assertEquals(24, FarmLifeSimStarter.PLOT_COUNT);
        assertEquals(3, FarmingTickSubsystem.CROPS.size());
        assertEquals(20, FarmLifeSimStarter.MAX_WATERINGS_PER_DAY);
    }

    @Test
    void simulationueber5TageLaesstGegossenePflanzenReifenUndSchreibtErloeseGut() {
        FarmLifeSimStarter farm = new FarmLifeSimStarter();
        for (int plot = 0; plot < WATERED_TURNIP_END; plot++) {
            assertTrue(farm.plant(plot, "turnip"));
        }
        for (int plot = WATERED_TURNIP_END; plot < WATERED_END; plot++) {
            assertTrue(farm.plant(plot, "potato"));
        }
        for (int plot = WATERED_END; plot < FarmLifeSimStarter.PLOT_COUNT; plot++) {
            assertTrue(farm.plant(plot, "potato"));
        }

        for (int day = 1; day <= 5; day++) {
            for (int plot = 0; plot < WATERED_END; plot++) {
                assertTrue(farm.water(plot), "Gießen an Tag " + day + " Feld " + plot);
            }
            farm.endDay();
        }

        assertEquals(5, farm.completedDays());
        assertEquals(6, farm.day());
        for (int plot = 0; plot < WATERED_END; plot++) {
            assertTrue(farm.isRipe(plot), "gegossenes Feld " + plot + " muss reif sein");
        }
        for (int plot = WATERED_END; plot < FarmLifeSimStarter.PLOT_COUNT; plot++) {
            assertFalse(farm.isRipe(plot), "ungegossenes Kontrollfeld " + plot + " darf nicht reifen");
            assertEquals(0, farm.growth(plot));
        }

        assertEquals(WATERED_END, farm.harvestRipe());
        long expected = (long) WATERED_TURNIP_END * FarmLifeSimStarter.SELL_PRICES.get("turnip")
                + (long) (WATERED_END - WATERED_TURNIP_END) * FarmLifeSimStarter.SELL_PRICES.get("potato");
        assertEquals(expected, farm.shipBox());
        assertEquals(expected, farm.balance());
        assertEquals(0, farm.harvestRipe(), "bereits geerntete Felder dürfen nicht doppelt zählen");
    }

    @Test
    void unbekannteSaatgutsorteWirdAbgelehnt() {
        FarmLifeSimStarter farm = new FarmLifeSimStarter();
        assertThrows(IllegalArgumentException.class, () -> farm.plant(0, "rose"));
    }
}
