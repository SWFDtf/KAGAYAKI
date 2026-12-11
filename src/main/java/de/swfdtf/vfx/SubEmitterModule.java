package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Löst einen Kind-Emitter bei Ereignissen eines Partikels aus und vererbt Position, Geschwindigkeit und Farbe
 * ({@code #4847}).
 *
 * <p>Je Ereignis entsteht genau eine Kind-Instanz am Ort des Partikels; sie startet im folgenden Update. Der
 * Kind-Emitter darf nicht loopen, damit ein Ereignis genau einen Burst erzeugt.</p>
 *
 * @param trigger auslösendes Ereignis
 * @param child Kind-Emitter (CPU, nicht loopend)
 * @param inheritVelocity Faktor, mit dem die Elterngeschwindigkeit zur Startgeschwindigkeit addiert wird
 * @param inheritColor ob die Elternfarbe die Kindfarbe moduliert
 */
public record SubEmitterModule(Trigger trigger, EmitterAsset child, float inheritVelocity, boolean inheritColor) {

    /** Auslösende Ereignisse. */
    public enum Trigger {
        /** Partikel entsteht. */
        BIRTH,
        /** Lebenszeit endet (auch durch Kollision). */
        DEATH,
        /** Partikel unterschreitet die Kollisionsebene (und stirbt dabei). */
        COLLISION
    }

    /**
     * Prüft die Angaben.
     *
     * @param trigger Ereignis
     * @param child Kind-Emitter
     * @param inheritVelocity Geschwindigkeitsfaktor
     * @param inheritColor Farbvererbung
     */
    public SubEmitterModule {
        Objects.requireNonNull(trigger, "trigger");
        Objects.requireNonNull(child, "child");
        if (child.looping() || child.simulation() != VfxSimTarget.CPU) {
            throw new IllegalArgumentException("Kind-Emitter muss ein nicht loopender CPU-Emitter sein");
        }
        if (!Float.isFinite(inheritVelocity)) {
            throw new IllegalArgumentException("inheritVelocity muss endlich sein");
        }
    }
}
