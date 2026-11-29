package de.swfdtf.core;

import java.util.List;
import java.util.Map;

/**
 * Gemeinsamer Vertrag eines Input-Kontexts im {@link InputActionStack} ({@code #2422}): entweder ein gestapeltes
 * {@link InputActionSet} (Gameplay, UI, Fahrzeug, Dialog …) oder ein additiver {@link InputActionLayer}, der einzelne
 * Aktionen seines Eltern-Sets überschattet.
 */
public sealed interface InputActionContext permits InputActionSet, InputActionLayer {

    /**
     * Eindeutiger Name des Kontexts.
     *
     * @return Name
     */
    String name();

    /**
     * Priorität; höhere Werte werden zuerst aufgelöst.
     *
     * @return Priorität
     */
    int priority();

    /**
     * Aktionen in Deklarationsreihenfolge mit ihren Steuer-IDs (siehe {@link InputActionStack#key(int)} u. a.).
     *
     * @return unveränderliche Zuordnung Aktion → Steuer-IDs
     */
    Map<String, List<String>> bindings();

    /**
     * Ob ausgelöste Aktionen ihre Steuerelemente für tiefere Kontexte verbrauchen (Consume-Semantik).
     *
     * @return {@code true}, wenn verbraucht wird
     */
    boolean consumesInput();
}
