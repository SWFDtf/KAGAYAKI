package de.swfdtf.physics;

/**
 * Optionaler Filter-Callback einer {@link PhysicsWorld} für Körperpaare ({@code #3633}).
 *
 * <p>Wird bei der Paarbildung der Broadphase aufgerufen, nachdem Kategorie-/Masken-Bits und {@link LayerMatrix}
 * das Paar zugelassen haben. Der Callback muss deterministisch und symmetrisch sein.</p>
 */
@FunctionalInterface
public interface CollisionPairFilter {

    /**
     * Entscheidet, ob ein Paar kollidieren darf.
     *
     * @param a erster Körper
     * @param b zweiter Körper
     * @return {@code true} = Paar bleibt erhalten
     */
    boolean shouldCollide(RigidBody a, RigidBody b);
}
