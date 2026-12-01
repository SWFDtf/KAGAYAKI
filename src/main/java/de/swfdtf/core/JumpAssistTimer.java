package de.swfdtf.core;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Deterministischer Sprung-Assistent mit Input-Buffer und Coyote-Time ({@code #2451}); beide Fenster kommen bei
 * jedem Update aus dem {@link AccessibilityTimingProfile}, sodass ein global geändertes Profil sofort wirkt.
 *
 * <p>Ein Sprung löst aus, sobald ein gepufferter Druck jünger als das Action-Buffer-Fenster ist und der Körper
 * steht oder den Boden vor höchstens der Coyote-Time verlassen hat. Zeiten sind Simulations-Nanosekunden
 * (z. B. Tick-Zeitstempel und Eingabe-Zeitstempel), daher bitgleich reproduzierbar.</p>
 */
public final class JumpAssistTimer {

    private static final long NONE = Long.MIN_VALUE;

    private final Supplier<AccessibilityTimingProfile> profile;
    private long pressNanos = NONE;
    private long lastGroundedNanos = NONE;

    /** Erzeugt einen Timer, der das globale Profil ({@link AccessibilityTimingProfile#global()}) nutzt. */
    public JumpAssistTimer() {
        this(AccessibilityTimingProfile::global);
    }

    /**
     * Erzeugt einen Timer mit eigener Profilquelle.
     *
     * @param profile Profilquelle (wird bei jedem Update gelesen)
     */
    public JumpAssistTimer(Supplier<AccessibilityTimingProfile> profile) {
        this.profile = Objects.requireNonNull(profile, "profile");
    }

    /**
     * Registriert einen Sprung-Tastendruck.
     *
     * @param nanos Zeitstempel des Drucks
     */
    public void pressJump(long nanos) {
        pressNanos = nanos;
    }

    /**
     * Wertet einen Simulationsschritt aus.
     *
     * @param nanos    Zeitstempel des Schritts
     * @param grounded ob der Körper in diesem Schritt Bodenkontakt hat
     * @return {@code true}, wenn in diesem Schritt ein Sprung ausgelöst wird
     */
    public boolean update(long nanos, boolean grounded) {
        AccessibilityTimingProfile p = profile.get();
        if (grounded) {
            lastGroundedNanos = nanos;
        }
        if (pressNanos == NONE) {
            return false;
        }
        long age = nanos - pressNanos;
        if (age > p.actionBufferNanos()) {
            pressNanos = NONE;
            return false;
        }
        if (age < 0) {
            return false;
        }
        boolean canJump = grounded || (lastGroundedNanos != NONE && nanos - lastGroundedNanos <= p.coyoteNanos());
        if (!canJump) {
            return false;
        }
        pressNanos = NONE;
        lastGroundedNanos = NONE;
        return true;
    }

    /** Verwirft gepufferte Drücke und Bodenkontakt. */
    public void reset() {
        pressNanos = NONE;
        lastGroundedNanos = NONE;
    }
}
