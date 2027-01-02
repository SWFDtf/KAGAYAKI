package de.swfdtf.physics;

/**
 * Callback für gebrochene Gelenke ({@code #3655}).
 */
@FunctionalInterface
public interface JointBreakListener {

    /**
     * Wird deterministisch nach dem Lösen der Geschwindigkeiten aufgerufen, sobald ein Gelenk seine konfigurierte
     * Bruchschwelle ({@code breakForce} oder {@code breakTorque}) überschritten hat.
     *
     * @param joint  das gebrochene Gelenk (bereits aus der Welt entfernt)
     * @param force  gemessene Reaktionskraft in Newton
     * @param torque gemessenes Reaktionsmoment in N·m
     */
    void onJointBreak(Joint joint, double force, double torque);
}
