package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link FarmSimClock} ({@code #3041}). */
class FarmSimClockTest {

    private static final FarmSimClock.Forecast DRY = day -> false;
    private static final FarmSimClock.Forecast RAIN_ON_DAY_TWO = day -> day == 2;

    @Test
    void unwateredFieldPausesExactlyOneDayAndRipensOneDayLaterThanWateredField() {
        FarmSimClock clock = new FarmSimClock(2, DRY);
        assertTrue(clock.plant(0, 3));
        assertTrue(clock.plant(1, 3));

        // Tag 1: beide gegossen -> wachsen auf 1.
        assertTrue(clock.water(0));
        assertTrue(clock.water(1));
        clock.sleepNextDay();
        assertEquals(1, clock.growth(0));
        assertEquals(1, clock.growth(1));

        // Tag 2: nur A gegossen -> B pausiert genau diesen Tag und bleibt bei 1 (nicht 0, nicht verwelkt).
        assertTrue(clock.water(0));
        FarmSimClock.DayReport day2 = clock.sleepNextDay();
        assertEquals(2, clock.growth(0));
        assertEquals(1, clock.growth(1));
        assertEquals(List.of(1), day2.paused());
        assertEquals(List.of(0), day2.grown());
        assertFalse(clock.isRipe(1));

        // Tag 3: beide gegossen -> A reif, B erst bei 2.
        assertTrue(clock.water(0));
        assertTrue(clock.water(1));
        clock.sleepNextDay();
        assertTrue(clock.isRipe(0));
        assertFalse(clock.isRipe(1));
        assertEquals(2, clock.growth(1));

        // Tag 4: B gegossen -> B reift genau einen Tag nach A.
        assertTrue(clock.water(1));
        clock.sleepNextDay();
        assertTrue(clock.isRipe(1));
        assertEquals(3, clock.growth(1));
    }

    @Test
    void wateringLastsOnlyOneDayBecauseMoistureEvaporatesAtSleep() {
        FarmSimClock clock = new FarmSimClock(1, DRY);
        assertTrue(clock.plant(0, 5));
        assertTrue(clock.water(0));
        assertTrue(clock.isMoist(0));

        FarmSimClock.DayReport firstDay = clock.sleepNextDay();

        assertEquals(List.of(0), firstDay.grown());
        assertFalse(clock.isMoist(0));
        assertEquals(List.of(0), clock.sleepNextDay().paused());
    }

    @Test
    void rainDayWaterAllPlantedFieldsWithoutPlayerInputAndTheyGrow() {
        FarmSimClock clock = new FarmSimClock(3, RAIN_ON_DAY_TWO);
        assertTrue(clock.plant(0, 5));
        assertTrue(clock.plant(1, 5));
        assertTrue(clock.plant(2, 5));
        assertFalse(clock.plant(2, 5), "belegtes Feld darf nicht erneut bepflanzt werden");

        // Tag 1 ist trocken, niemand gießt: alle drei pausieren. Der Bericht meldet das Wetter des neuen Tags 2.
        FarmSimClock.DayReport endOfDayOne = clock.sleepNextDay();
        assertEquals(2, endOfDayOne.day());
        assertTrue(endOfDayOne.rain());
        assertEquals(List.of(0, 1, 2), endOfDayOne.paused());
        assertEquals(0, clock.growth(0));

        // Tag 2 regnet: alle bepflanzten Felder sind zu Tagesbeginn ohne Eingabe feucht.
        assertTrue(clock.rainToday());
        assertTrue(clock.isMoist(0));
        assertTrue(clock.isMoist(1));
        assertTrue(clock.isMoist(2));

        FarmSimClock.DayReport endOfDayTwo = clock.sleepNextDay();
        assertEquals(List.of(0, 1, 2), endOfDayTwo.grown());
        assertTrue(endOfDayTwo.paused().isEmpty());
        assertEquals(1, clock.growth(0));
        assertEquals(1, clock.growth(1));
        assertEquals(1, clock.growth(2));
    }

    @Test
    void fieldPlantedOnRainyDayIsWateredImmediately() {
        FarmSimClock clock = new FarmSimClock(1, day -> true);
        assertTrue(clock.rainToday());
        assertTrue(clock.plant(0, 2));
        assertTrue(clock.isMoist(0));
    }

    @Test
    void segmentsAdvanceUntilNightAndSleepResetsThemToMorning() {
        FarmSimClock clock = new FarmSimClock(1, DRY);
        assertEquals(FarmSimClock.DayPart.MORNING, clock.dayPart());
        assertEquals(FarmSimClock.DayPart.DAY, clock.advanceSegment());
        assertEquals(FarmSimClock.DayPart.EVENING, clock.advanceSegment());
        assertEquals(FarmSimClock.DayPart.NIGHT, clock.advanceSegment());
        assertEquals(FarmSimClock.DayPart.NIGHT, clock.advanceSegment());

        clock.sleepNextDay();

        assertEquals(FarmSimClock.DayPart.MORNING, clock.dayPart());
        assertEquals(2, clock.day());
    }

    @Test
    void waterCostsStaminaRejectsEmptyFieldsAndSleepRestoresStamina() {
        FarmSimClock clock = new FarmSimClock(1, DRY);
        assertFalse(clock.water(0), "leeres Feld darf nicht bewässert werden");
        assertTrue(clock.plant(0, 4));

        int waterings = FarmSimClock.MAX_STAMINA / FarmSimClock.WATER_COST;
        for (int i = 0; i < waterings; i++) {
            assertTrue(clock.water(0));
        }
        assertEquals(0, clock.stamina());
        assertFalse(clock.water(0), "ohne Ausdauer keine Bewässerung");

        clock.sleepNextDay();

        assertEquals(FarmSimClock.MAX_STAMINA, clock.stamina());
        assertTrue(clock.water(0));
    }

    @Test
    void rejectsInvalidPlotIndexAndEmptyFieldCount() {
        assertThrows(IllegalArgumentException.class, () -> new FarmSimClock(0, DRY));
        FarmSimClock clock = new FarmSimClock(2, DRY);
        assertThrows(IllegalArgumentException.class, () -> clock.water(2));
    }
}
