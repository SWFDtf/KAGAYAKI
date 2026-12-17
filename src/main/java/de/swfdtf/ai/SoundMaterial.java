package de.swfdtf.ai;

/**
 * Material einer Wand mit Transmissionsverlust ({@code #4439}). Der Wert ist die Dämpfung in dB je Durchquerung.
 */
public enum SoundMaterial {

    /** Beton: dichte Wand, hohe Dämpfung. */
    CONCRETE(30.0),
    /** Ziegel. */
    BRICK(20.0),
    /** Holz: geringe Dämpfung. */
    WOOD(8.0),
    /** Glas: kaum Dämpfung. */
    GLASS(4.0);

    private final double transmissionLossDb;

    SoundMaterial(double transmissionLossDb) {
        this.transmissionLossDb = transmissionLossDb;
    }

    /**
     * Gibt den Transmissionsverlust je Durchquerung zurück.
     *
     * @return Dämpfung in dB
     */
    public double transmissionLossDb() {
        return transmissionLossDb;
    }
}
