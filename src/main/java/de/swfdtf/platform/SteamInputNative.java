package de.swfdtf.platform;

/**
 * Teilmenge der Steam-Input-API ({@code ISteamInput}) in Java-Typen ({@code #2435}). Implementierungen binden die
 * native Steam-Bibliothek (siehe {@link FfmSteamInputNative}); Handles sind die 64-Bit-Werte der Steam-API.
 */
public interface SteamInputNative extends AutoCloseable {

    /**
     * Digitale Aktion ({@code InputDigitalActionData_t}).
     *
     * @param state gedrückt
     * @param active Aktion im aktuellen Action-Set aktiv
     */
    record DigitalActionData(boolean state, boolean active) {
    }

    /**
     * Analoge Aktion ({@code InputAnalogActionData_t}).
     *
     * @param mode Quellmodus ({@code EInputSourceMode})
     * @param x horizontale Auslenkung
     * @param y vertikale Auslenkung
     * @param active Aktion im aktuellen Action-Set aktiv
     */
    record AnalogActionData(int mode, float x, float y, boolean active) {
    }

    /**
     * Bewegungsdaten ({@code InputMotionData_t}).
     *
     * @param rotationQuaternion Orientierung als Quaternion (x, y, z, w)
     * @param positionAcceleration lineare Beschleunigung (x, y, z)
     * @param rotationVelocity Winkelgeschwindigkeit (x, y, z)
     */
    record MotionData(float[] rotationQuaternion, float[] positionAcceleration, float[] rotationVelocity) {
    }

    /**
     * Initialisiert Steam Input ({@code Init}).
     *
     * @return {@code true} bei Erfolg
     */
    boolean init();

    /** Verarbeitet einen Frame ({@code RunFrame}). */
    void runFrame();

    /**
     * Löst ein Action-Set auf ({@code GetActionSetHandle}).
     *
     * @param name Name aus der Steam-Input-Konfiguration
     * @return Handle, {@code 0} wenn unbekannt
     */
    long actionSetHandle(String name);

    /**
     * Aktiviert ein Action-Set für einen Controller ({@code ActivateActionSet}).
     *
     * @param controller Controller-Handle
     * @param actionSet Action-Set-Handle
     */
    void activateActionSet(long controller, long actionSet);

    /**
     * Löst eine digitale Aktion auf ({@code GetDigitalActionHandle}).
     *
     * @param name Aktionsname
     * @return Handle, {@code 0} wenn unbekannt
     */
    long digitalActionHandle(String name);

    /**
     * Löst eine analoge Aktion auf ({@code GetAnalogActionHandle}).
     *
     * @param name Aktionsname
     * @return Handle, {@code 0} wenn unbekannt
     */
    long analogActionHandle(String name);

    /**
     * Liest den Zustand einer digitalen Aktion ({@code GetDigitalActionData}).
     *
     * @param controller Controller-Handle
     * @param action Aktions-Handle
     * @return Zustand
     */
    DigitalActionData digitalActionData(long controller, long action);

    /**
     * Liest den Zustand einer analogen Aktion ({@code GetAnalogActionData}).
     *
     * @param controller Controller-Handle
     * @param action Aktions-Handle
     * @return Zustand
     */
    AnalogActionData analogActionData(long controller, long action);

    /**
     * Liest die Bewegungsdaten eines Controllers ({@code GetMotionData}).
     *
     * @param controller Controller-Handle
     * @return Bewegungsdaten
     */
    MotionData motionData(long controller);

    /**
     * Liefert die verbundenen Controller ({@code GetConnectedControllers}).
     *
     * @return Controller-Handles
     */
    long[] connectedControllers();

    @Override
    void close();
}
