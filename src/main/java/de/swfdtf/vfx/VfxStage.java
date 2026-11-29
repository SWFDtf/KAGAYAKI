package de.swfdtf.vfx;

/**
 * Stufe eines Partikel-Moduls im Modul-Stack eines {@link EmitterAsset} ({@code #4825}).
 *
 * <p>Die Deklarationsreihenfolge ist die einzig gültige Reihenfolge im Stack: alle {@link #SPAWN}-Module vor allen
 * {@link #INIT}-Modulen, diese vor {@link #UPDATE} und zuletzt {@link #RENDER}.</p>
 */
public enum VfxStage {
    /** Erzeugungsrate und Bursts. */
    SPAWN,
    /** Initialisierung neuer Partikel. */
    INIT,
    /** Simulation je Frame. */
    UPDATE,
    /** Darstellung. */
    RENDER
}
