package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Eine bewegte Entity im {@link PortalGraph} ({@code #3826}). Beim Durchschreiten eines Portals wechselt nur der
 * Raum und die Position wird verschoben; Entity-ID, Objektidentität und Geschwindigkeit bleiben erhalten.
 */
public final class PortalTraveler {

    private final long entityId;
    private WorldSpace space;
    private Vec3 position;
    private Vec3 velocity;
    private int transfers;

    PortalTraveler(long entityId, WorldSpace space, Vec3 position, Vec3 velocity) {
        this.entityId = entityId;
        this.space = Objects.requireNonNull(space, "space");
        this.position = Objects.requireNonNull(position, "position");
        this.velocity = Objects.requireNonNull(velocity, "velocity");
    }

    /**
     * Stabile Entity-ID.
     *
     * @return ID
     */
    public long entityId() {
        return entityId;
    }

    /**
     * Aktueller Raum.
     *
     * @return Raum
     */
    public WorldSpace space() {
        return space;
    }

    /**
     * Position in Koordinaten des aktuellen Raums.
     *
     * @return Position
     */
    public Vec3 position() {
        return position;
    }

    /**
     * Lineare Geschwindigkeit (Einheiten pro Sekunde).
     *
     * @return Geschwindigkeit
     */
    public Vec3 velocity() {
        return velocity;
    }

    /**
     * Setzt die Geschwindigkeit.
     *
     * @param velocity neue Geschwindigkeit
     */
    public void setVelocity(Vec3 velocity) {
        this.velocity = Objects.requireNonNull(velocity, "velocity");
    }

    /**
     * Anzahl bisheriger Portal-Transfers.
     *
     * @return Anzahl
     */
    public int transferCount() {
        return transfers;
    }

    void moveTo(Vec3 newPosition) {
        this.position = newPosition;
    }

    void transfer(WorldSpace target, Vec3 newPosition) {
        this.space = target;
        this.position = newPosition;
        transfers++;
    }
}
