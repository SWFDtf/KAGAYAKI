package de.swfdtf.platform;

import de.swfdtf.core.GameClock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belege für {@code #5605}. */
class ParkModeControllerTest {

    @Test
    void simulatedDrivePausesEngineClockAndParkingResumesIt() {
        GameClock clock = new GameClock();
        SimulatedVehicle vehicle = new SimulatedVehicle();
        ParkModeController mode = new ParkModeController(vehicle, clock);
        for (int i = 0; i < 60; i++) {
            clock.advanceFrame(GameClock.FIXED_TIMESTEP * 1.001);
        }
        long before = clock.getTickCount();
        assertTrue(before > 0 && mode.allowsInput());

        vehicle.set(DrivingState.DRIVING);
        for (int i = 0; i < 60; i++) {
            clock.advanceFrame(GameClock.FIXED_TIMESTEP * 1.001);
        }
        assertTrue(clock.isPaused());
        assertFalse(mode.allowsInput());
        assertEquals(before, clock.getTickCount());

        vehicle.set(DrivingState.PARKED);
        clock.advanceFrame(GameClock.FIXED_TIMESTEP * 1.001);
        assertFalse(clock.isPaused());
        assertTrue(mode.allowsInput());
        assertTrue(clock.getTickCount() > before);
    }

    @Test
    void unknownStateLocksAndOwnPauseSurvivesDrive() {
        GameClock clock = new GameClock();
        SimulatedVehicle vehicle = new SimulatedVehicle();
        ParkModeController mode = new ParkModeController(vehicle, clock);
        clock.setPaused(true);
        vehicle.set(DrivingState.UNKNOWN);
        assertFalse(mode.allowsInput());
        vehicle.set(DrivingState.PARKED);
        assertTrue(clock.isPaused());
    }
}
