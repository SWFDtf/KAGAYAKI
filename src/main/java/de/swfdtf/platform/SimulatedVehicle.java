package de.swfdtf.platform;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Simuliertes Fahrzeug für Prototyp und Tests ({@code #5605}). */
public final class SimulatedVehicle implements VehicleStateSource {

    private final List<Consumer<DrivingState>> listeners = new CopyOnWriteArrayList<>();
    private volatile DrivingState state = DrivingState.PARKED;

    /** Erzeugt ein geparktes Fahrzeug. */
    public SimulatedVehicle() {
    }

    @Override
    public void listen(Consumer<DrivingState> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
        listener.accept(state);
    }

    /**
     * Setzt den Fahrzustand und benachrichtigt alle Beobachter.
     *
     * @param next neuer Zustand
     */
    public void set(DrivingState next) {
        state = Objects.requireNonNull(next, "next");
        listeners.forEach(l -> l.accept(next));
    }
}
