package de.swfdtf.platform;

import de.swfdtf.core.GameClock;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Infotainment-Parkmodus ({@code #5605}): pausiert das Spiel und sperrt Eingaben, solange das Fahrzeug nicht
 * geparkt ist, und setzt beim Parken fort. Eine vom Spieler selbst gesetzte Pause bleibt erhalten.
 *
 * <p>Bewertung Android Automotive: Apps der Kategorie „Video/Spiel“ dürfen dort nur im Parkzustand laufen; der
 * Fahrzustand käme über {@code android.car} ({@code CarUxRestrictionsManager}). Diese Brücke braucht Android-SDK
 * und Automotive-Emulator und ist nicht enthalten.</p>
 */
public final class ParkModeController {

    private final BooleanSupplier paused;
    private final Consumer<Boolean> setPaused;
    private volatile boolean locked;
    private boolean pausedByUs;

    /**
     * Koppelt die Simulationsuhr an das Fahrzeug.
     *
     * @param source Fahrzustand
     * @param clock  Uhr der Engine
     */
    public ParkModeController(VehicleStateSource source, GameClock clock) {
        this(source, clock::isPaused, clock::setPaused);
    }

    /**
     * Koppelt ein beliebiges pausierbares System an das Fahrzeug.
     *
     * @param source    Fahrzustand
     * @param paused    liest den Pausenzustand
     * @param setPaused setzt den Pausenzustand
     */
    public ParkModeController(VehicleStateSource source, BooleanSupplier paused, Consumer<Boolean> setPaused) {
        this.paused = Objects.requireNonNull(paused, "paused");
        this.setPaused = Objects.requireNonNull(setPaused, "setPaused");
        Objects.requireNonNull(source, "source").listen(this::onState);
    }

    private synchronized void onState(DrivingState state) {
        boolean lock = state != DrivingState.PARKED;
        if (lock == locked) {
            return;
        }
        locked = lock;
        if (lock) {
            pausedByUs = !paused.getAsBoolean();
            if (pausedByUs) {
                setPaused.accept(true);
            }
        } else if (pausedByUs) {
            pausedByUs = false;
            setPaused.accept(false);
        }
    }

    /**
     * Gibt an, ob Spieleingaben angenommen werden dürfen.
     *
     * @return {@code false} während der Fahrt
     */
    public boolean allowsInput() {
        return !locked;
    }
}
