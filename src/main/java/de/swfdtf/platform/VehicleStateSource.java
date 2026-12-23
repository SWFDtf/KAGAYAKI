package de.swfdtf.platform;

import java.util.function.Consumer;

/**
 * Quelle des Fahrzustands ({@code #5605}). Unter Android Automotive wäre das eine Brücke zu
 * {@code CarUxRestrictionsManager}; in diesem Stand gibt es nur {@link SimulatedVehicle}.
 */
public interface VehicleStateSource {

    /**
     * Registriert einen Beobachter; er erhält sofort den aktuellen Zustand.
     *
     * @param listener Beobachter
     */
    void listen(Consumer<DrivingState> listener);
}
