package de.swfdtf.state;

/** Test-Entität mit {@link Replicated}-Feldern ({@code #5034}, {@code #5035}); der Adapter wird generiert. */
public final class ReplicatedUnit {

    @Replicated float x;
    @Replicated float y;
    @Replicated float rotation;
    @Replicated int health;
    @Replicated short animation;
    @Replicated boolean alive;
    @Replicated byte team;
    @Replicated(ownerOnly = true) long secret;
    @Replicated(ownerOnly = true) double cooldown;
    int notReplicated;
}
