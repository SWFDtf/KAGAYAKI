package de.swfdtf.gameplay;

import de.swfdtf.state.StateStore;

import java.util.Objects;

/**
 * Hitstop-, Knockback- und Invincibility-Frame-Controller für {@code ACTION_PLATFORMER_2D} ({@code #3063}):
 * fügt Treffern einen 50-ms-Hitstop (3 Frames bei 60 Hz), gerichteten Rückstoß und 1,0 s Blink-Unverwundbarkeit
 * hinzu. Während aktiver I-Frames werden weitere Kontaktschäden zuverlässig ignoriert. Nicht thread-sicher.
 */
public final class CombatJuiceController {

    /** Standarddauer des Treffer-Hitstops in Millisekunden (3 Frames bei 60 Hz). */
    public static final int DEFAULT_HITSTOP_MILLIS = 50;
    /** Standarddauer der Unverwundbarkeit (I-Frames) in Millisekunden (60 Frames bei 60 Hz). */
    public static final int DEFAULT_INVINCIBILITY_MILLIS = 1000;
    /** Standard-Blinkintervall während der Unverwundbarkeit in Millisekunden. */
    public static final int DEFAULT_BLINK_INTERVAL_MILLIS = 80;
    /** Standard-Rückstoßgeschwindigkeit horizontal in Einheiten je Sekunde. */
    public static final double DEFAULT_KNOCKBACK_SPEED_X = 280.0;
    /** Standard-Rückstoßgeschwindigkeit vertikal (negativ = aufwärts). */
    public static final double DEFAULT_KNOCKBACK_SPEED_Y = -240.0;
    /** Standard-Abklingrate des horizontalen Rückstoßes in Einheiten je Sekunde². */
    public static final double DEFAULT_KNOCKBACK_DECAY = 1200.0;

    /** Ganzzahlige Zeitbasis: 60 000 Ticks je Sekunde (1 ms = 60 Ticks, 1 Frame bei 60 Hz = 1 000 Ticks). */
    private static final long TICKS_PER_SECOND = 60_000L;
    private static final long TICKS_PER_MILLIS = 60L;

    /**
     * Parameter des Treffer-Feedbacks.
     *
     * @param hitstopMillis       Hitstop-Dauer in Millisekunden ({@code >= 0})
     * @param invincibilityMillis Unverwundbarkeitsdauer in Millisekunden ({@code >= 0})
     * @param blinkIntervalMillis Blinkintervall in Millisekunden ({@code >= 1})
     * @param knockbackSpeedX     horizontaler Rückstoßbetrag ({@code >= 0})
     * @param knockbackSpeedY     vertikaler Rückstoßimpuls (negativ = nach oben)
     * @param knockbackDecay      Abklingrate des Rückstoßes ({@code >= 0})
     */
    public record Config(
            int hitstopMillis,
            int invincibilityMillis,
            int blinkIntervalMillis,
            double knockbackSpeedX,
            double knockbackSpeedY,
            double knockbackDecay
    ) {
        /** Standardkonfiguration: 50 ms Hitstop, 1,0 s I-Frames, gerichteter Rückstoß. */
        public static final Config DEFAULT = new Config(
                DEFAULT_HITSTOP_MILLIS,
                DEFAULT_INVINCIBILITY_MILLIS,
                DEFAULT_BLINK_INTERVAL_MILLIS,
                DEFAULT_KNOCKBACK_SPEED_X,
                DEFAULT_KNOCKBACK_SPEED_Y,
                DEFAULT_KNOCKBACK_DECAY
        );

        /** Prüft die Parameter. */
        public Config {
            if (hitstopMillis < 0 || invincibilityMillis < 0 || blinkIntervalMillis < 1
                    || knockbackSpeedX < 0.0 || knockbackDecay < 0.0) {
                throw new IllegalArgumentException("Ungültige CombatJuice-Konfiguration");
            }
        }
    }

    /**
     * Ergebnis einer Kontaktschadensprüfung.
     *
     * @param accepted            {@code true}, wenn der Treffer wirksam wurde ({@code false} während I-Frames)
     * @param damageApplied       angewendeter Schaden ({@code 0}, wenn ignoriert)
     * @param knockbackVx         ausgelöster horizontaler Rückstoß
     * @param knockbackVy         ausgelöster vertikaler Rückstoß
     * @param hitstopMillis       verbleibender Hitstop in Millisekunden
     * @param invincibilityMillis verbleibende I-Frames in Millisekunden
     */
    public record HitResult(
            boolean accepted,
            int damageApplied,
            double knockbackVx,
            double knockbackVy,
            int hitstopMillis,
            int invincibilityMillis
    ) {
    }

    private final Config config;
    private long hitstopTicks;
    private long invincibilityTicks;
    private long invincibilityElapsedTicks;
    private double knockbackVx;
    private double knockbackVy;
    private boolean knockbackPending;
    private int acceptedHits;
    private int ignoredHits;
    private int totalDamage;

    /** Erzeugt den Controller mit Standardwerten (50 ms Hitstop, 1,0 s I-Frames). */
    public CombatJuiceController() {
        this(Config.DEFAULT);
    }

    /**
     * Erzeugt den Controller mit eigener Konfiguration.
     *
     * @param config Parameter
     */
    public CombatJuiceController(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Verarbeitet Kontaktschaden und richtet den Rückstoß von {@code sourceX} weg in Richtung {@code targetX}.
     *
     * @param damage  Schadenspunkte ({@code >= 0})
     * @param sourceX X-Koordinate der Gefahrenquelle
     * @param targetX X-Koordinate des Spielers
     * @return Trefferergebnis ({@code accepted == false} bei aktiven I-Frames)
     */
    public HitResult onContactDamage(int damage, double sourceX, double targetX) {
        int dir = targetX >= sourceX ? 1 : -1;
        return onContactDamage(damage, dir);
    }

    /**
     * Verarbeitet Kontaktschaden mit expliziter Rückstoßrichtung ({@code -1} links, {@code +1} rechts).
     *
     * @param damage       Schadenspunkte ({@code >= 0})
     * @param knockbackDir Rückstoßrichtung ({@code < 0} nach links, sonst nach rechts)
     * @return Trefferergebnis ({@code accepted == false} bei aktiven I-Frames)
     */
    public HitResult onContactDamage(int damage, int knockbackDir) {
        if (damage < 0) {
            throw new IllegalArgumentException("damage < 0: " + damage);
        }
        if (isInvincible()) {
            ignoredHits++;
            return new HitResult(false, 0, 0.0, 0.0, hitstopRemainingMillis(), invincibilityRemainingMillis());
        }
        int dir = knockbackDir < 0 ? -1 : 1;
        hitstopTicks = config.hitstopMillis() * TICKS_PER_MILLIS;
        invincibilityTicks = config.invincibilityMillis() * TICKS_PER_MILLIS;
        invincibilityElapsedTicks = 0L;
        knockbackVx = dir * config.knockbackSpeedX();
        knockbackVy = config.knockbackSpeedY();
        knockbackPending = true;
        acceptedHits++;
        totalDamage += damage;
        return new HitResult(true, damage, knockbackVx, knockbackVy,
                config.hitstopMillis(), config.invincibilityMillis());
    }

    /**
     * Schaltet den Controller um genau einen 60-Hz-Frame weiter.
     *
     * @return {@code false}, solange Hitstop die Spielsimulation einfriert, sonst {@code true}
     */
    public boolean stepFrame() {
        return step(1.0 / 60.0);
    }

    /**
     * Schaltet den Controller um {@code dtSeconds} Sekunden weiter.
     *
     * @param dtSeconds Zeitschritt in Sekunden ({@code >= 0})
     * @return {@code false}, solange Hitstop aktiv ist (Simulation pausiert), sonst {@code true}
     */
    public boolean step(double dtSeconds) {
        if (dtSeconds < 0.0 || !Double.isFinite(dtSeconds)) {
            throw new IllegalArgumentException("Ungültiges dtSeconds: " + dtSeconds);
        }
        long dtTicks = Math.round(dtSeconds * TICKS_PER_SECOND);
        if (hitstopTicks > 0L) {
            hitstopTicks = Math.max(0L, hitstopTicks - dtTicks);
            return false;
        }
        if (invincibilityTicks > 0L) {
            invincibilityTicks = Math.max(0L, invincibilityTicks - dtTicks);
            invincibilityElapsedTicks += dtTicks;
        }
        if (knockbackVx != 0.0) {
            double decay = config.knockbackDecay() * dtSeconds;
            if (Math.abs(knockbackVx) <= decay) {
                knockbackVx = 0.0;
            } else {
                knockbackVx -= Math.signum(knockbackVx) * decay;
            }
        }
        return true;
    }

    /**
     * Prüft einmalig, ob ein neuer Rückstoßimpuls nach dem Hitstop auf einen Physikkörper übertragen werden soll.
     *
     * @return {@code true}, wenn ein offener Rückstoßimpuls abgeholt wurde
     */
    public boolean consumePendingKnockback() {
        if (hitstopTicks > 0L || !knockbackPending) {
            return false;
        }
        knockbackPending = false;
        return true;
    }

    /**
     * Gibt an, ob der Treffer-Hitstop noch aktiv ist.
     *
     * @return {@code true} während Hitstop
     */
    public boolean isHitstopActive() {
        return hitstopTicks > 0L;
    }

    /**
     * Gibt an, ob Unverwundbarkeit (I-Frames oder laufender Hitstop) aktiv ist.
     *
     * @return {@code true} solange weitere Kontaktschäden ignoriert werden
     */
    public boolean isInvincible() {
        return invincibilityTicks > 0L || hitstopTicks > 0L;
    }

    /**
     * Liefert die aktuelle Blink-Sichtbarkeit des Spieler-Sprites während aktiver I-Frames.
     *
     * @return {@code true} sichtbar, {@code false} in der Blink-Aus-Phase
     */
    public boolean isSpriteVisible() {
        if (invincibilityTicks <= 0L) {
            return true;
        }
        long period = config.blinkIntervalMillis() * TICKS_PER_MILLIS;
        return ((invincibilityElapsedTicks / period) & 1L) == 0L;
    }

    /**
     * Verbleibende Hitstop-Dauer in Millisekunden (aufgerundet).
     *
     * @return Millisekunden
     */
    public int hitstopRemainingMillis() {
        return (int) ((hitstopTicks + TICKS_PER_MILLIS - 1L) / TICKS_PER_MILLIS);
    }

    /**
     * Verbleibende I-Frame-Dauer in Millisekunden (aufgerundet).
     *
     * @return Millisekunden
     */
    public int invincibilityRemainingMillis() {
        return (int) ((invincibilityTicks + TICKS_PER_MILLIS - 1L) / TICKS_PER_MILLIS);
    }

    /**
     * Aktuelle horizontale Rückstoßgeschwindigkeit.
     *
     * @return vx
     */
    public double knockbackVx() {
        return knockbackVx;
    }

    /**
     * Ausgelöste vertikale Rückstoßgeschwindigkeit.
     *
     * @return vy
     */
    public double knockbackVy() {
        return knockbackVy;
    }

    /**
     * Anzahl wirksamer Treffer.
     *
     * @return Trefferzahl
     */
    public int acceptedHits() {
        return acceptedHits;
    }

    /**
     * Anzahl durch I-Frames ignorierter Kontaktschäden.
     *
     * @return ignorierte Treffer
     */
    public int ignoredHits() {
        return ignoredHits;
    }

    /**
     * Summe des tatsächlich angewendeten Schadens.
     *
     * @return Gesamtschaden
     */
    public int totalDamage() {
        return totalDamage;
    }

    /**
     * Speichert die relevanten Timer als primitive Werte in den {@link StateStore}.
     *
     * @param state  Spielzustand
     * @param prefix Schlüsselpräfix (z. B. {@code "juice_"})
     */
    public void syncToState(StateStore state, String prefix) {
        Objects.requireNonNull(state, "state");
        String p = prefix == null ? "" : prefix;
        state.set(p + "hitstop_ms", hitstopRemainingMillis());
        state.set(p + "iframe_ms", invincibilityRemainingMillis());
        state.set(p + "invincible", isInvincible());
        state.set(p + "kb_vx", knockbackVx);
        state.set(p + "kb_vy", knockbackVy);
        state.set(p + "hits", acceptedHits);
    }

    /**
     * Rekonstruiert einen {@link CombatJuiceController} aus zuvor mit {@link #syncToState(StateStore, String)}
     * gespeicherten Werten.
     *
     * @param state  Spielzustand
     * @param prefix Schlüsselpräfix
     * @return wiederhergestellter Controller
     */
    public static CombatJuiceController fromState(StateStore state, String prefix) {
        Objects.requireNonNull(state, "state");
        String p = prefix == null ? "" : prefix;
        CombatJuiceController controller = new CombatJuiceController();
        controller.hitstopTicks = Math.max(0, state.getInt(p + "hitstop_ms", 0)) * TICKS_PER_MILLIS;
        controller.invincibilityTicks = Math.max(0, state.getInt(p + "iframe_ms", 0)) * TICKS_PER_MILLIS;
        controller.knockbackVx = state.getDouble(p + "kb_vx", 0.0);
        controller.knockbackVy = state.getDouble(p + "kb_vy", 0.0);
        controller.acceptedHits = Math.max(0, state.getInt(p + "hits", 0));
        return controller;
    }
}
