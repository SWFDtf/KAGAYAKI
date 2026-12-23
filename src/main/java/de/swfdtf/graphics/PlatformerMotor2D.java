package de.swfdtf.graphics;

/**
 * Platformer-Motor ({@code #1046}) mit gedämpftem Wandgleiten, gerichtetem Wand-Absprung samt Input-Lock und
 * automatischer Corner-Correction an Deckenkanten.
 *
 * <p>Der Körper ist ein AABB ({@code x, y} = linke obere Ecke, Y nach unten) in Pixeln. Bewegung erfolgt achsenweise
 * in Teilschritten von höchstens einem Pixel mit Bisektion der letzten Strecke, ist also unabhängig von der
 * Schrittweite tunnelsicher.</p>
 *
 * <ul>
 *   <li><b>Wandgleiten:</b> in der Luft, fallend und mit Eingabe gegen eine Wand wird die Schwerkraft gedämpft und
 *       die Fallgeschwindigkeit auf {@code wallSlideSpeed} begrenzt.</li>
 *   <li><b>Wand-Absprung:</b> Sprung an der Wand setzt eine Geschwindigkeit von der Wand weg; für
 *       {@code wallJumpLockTime} Sekunden wird die horizontale Eingabe ignoriert.</li>
 *   <li><b>Corner-Correction:</b> stößt der Kopf beim Aufsteigen an eine Deckenkante und genügt eine horizontale
 *       Verschiebung von höchstens {@code cornerCorrection} Pixeln, um frei zu kommen, wird X verschoben und die
 *       Aufwärtsbewegung ohne Geschwindigkeitsverlust fortgesetzt.</li>
 * </ul>
 */
public final class PlatformerMotor2D {

    /**
     * Bewegungsparameter.
     *
     * @param gravity               Schwerkraft in px/s²
     * @param maxFallSpeed          maximale Fallgeschwindigkeit in px/s
     * @param runSpeed              Lauftempo in px/s
     * @param groundAccel           Bodenbeschleunigung in px/s²
     * @param airAccel              Luftbeschleunigung in px/s²
     * @param jumpSpeed             Absprunggeschwindigkeit nach oben in px/s
     * @param wallSlideSpeed        maximale Fallgeschwindigkeit beim Wandgleiten in px/s
     * @param wallSlideGravityScale Schwerkraftfaktor beim Wandgleiten (Dämpfung)
     * @param wallJumpSpeedX        horizontale Absprunggeschwindigkeit von der Wand weg in px/s
     * @param wallJumpSpeedY        vertikale Absprunggeschwindigkeit in px/s
     * @param wallJumpLockTime      Dauer des Input-Locks nach dem Wand-Absprung in s
     * @param cornerCorrection      maximale automatische X-Verschiebung an Deckenkanten in px
     */
    public record Config(double gravity, double maxFallSpeed, double runSpeed, double groundAccel, double airAccel,
                         double jumpSpeed, double wallSlideSpeed, double wallSlideGravityScale,
                         double wallJumpSpeedX, double wallJumpSpeedY, double wallJumpLockTime,
                         double cornerCorrection) {

        /**
         * Standardwerte.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(1800.0, 600.0, 200.0, 2400.0, 1200.0, 520.0, 60.0, 0.25, 240.0, 480.0, 0.18, 6.0);
        }
    }

    private static final double GROUND_PROBE = 1.0;
    private static final double WALL_PROBE = 1.0;

    private final SolidWorld2D world;
    private final Config cfg;
    private final double width;
    private final double height;
    private double x;
    private double y;
    private double vx;
    private double vy;
    private boolean grounded;
    private int wallDir;
    private boolean wallSliding;
    private double lockRemaining;
    private int facing = 1;
    private JumpGravity2D jumpGravity;

    /**
     * Erzeugt einen Motor.
     *
     * @param world  Kollisionswelt
     * @param config Parameter
     * @param width  Körperbreite in px
     * @param height Körperhöhe in px
     */
    public PlatformerMotor2D(SolidWorld2D world, Config config, double width, double height) {
        this.world = world;
        this.cfg = config;
        this.width = width;
        this.height = height;
    }

    /**
     * Setzt die Position und löscht die Geschwindigkeit.
     *
     * @param px linke Kante
     * @param py obere Kante
     */
    public void setPosition(double px, double py) {
        x = px;
        y = py;
        vx = 0.0;
        vy = 0.0;
        refreshContacts();
    }

    /**
     * Setzt die Geschwindigkeit.
     *
     * @param nvx X-Geschwindigkeit in px/s
     * @param nvy Y-Geschwindigkeit in px/s
     */
    public void setVelocity(double nvx, double nvy) {
        vx = nvx;
        vy = nvy;
    }

    /**
     * Linke Kante.
     *
     * @return X
     */
    public double x() {
        return x;
    }

    /**
     * Obere Kante.
     *
     * @return Y
     */
    public double y() {
        return y;
    }

    /**
     * X-Geschwindigkeit.
     *
     * @return px/s
     */
    public double vx() {
        return vx;
    }

    /**
     * Y-Geschwindigkeit.
     *
     * @return px/s (positiv = abwärts)
     */
    public double vy() {
        return vy;
    }

    /**
     * Körperbreite.
     *
     * @return Breite in px
     */
    public double width() {
        return width;
    }

    /**
     * Körperhöhe.
     *
     * @return Höhe in px
     */
    public double height() {
        return height;
    }

    /**
     * Blickrichtung (Richtung der zuletzt gedrückten horizontalen Eingabe).
     *
     * @return {@code -1} oder {@code 1}
     */
    public int facing() {
        return facing;
    }

    /**
     * Steht der Körper auf festem Grund?
     *
     * @return {@code true} am Boden
     */
    public boolean isGrounded() {
        return grounded;
    }

    /**
     * Gleitet der Körper gerade an einer Wand?
     *
     * @return {@code true} beim Wandgleiten
     */
    public boolean isWallSliding() {
        return wallSliding;
    }

    /**
     * Wandkontakt.
     *
     * @return {@code -1} links, {@code 1} rechts, {@code 0} keiner
     */
    public int wallDirection() {
        return wallDir;
    }

    /**
     * Verbleibende Input-Lock-Zeit nach einem Wand-Absprung.
     *
     * @return Sekunden
     */
    public double inputLockRemaining() {
        return lockRemaining;
    }

    /**
     * Aktiviert die phasenabhängige Sprung-Schwerkraft ({@code #1087}).
     *
     * @param curve Kurve oder {@code null} für die konstante Schwerkraft aus {@link Config}
     */
    public void setJumpGravity(JumpGravity2D curve) {
        this.jumpGravity = curve;
    }

    /**
     * Simuliert einen Zeitschritt mit gehaltener Sprungtaste.
     *
     * @param dt          Schrittweite in s
     * @param moveX       horizontale Eingabe in {@code [-1, 1]}
     * @param jumpPressed {@code true} im Frame des Tastendrucks
     */
    public void step(double dt, double moveX, boolean jumpPressed) {
        step(dt, moveX, jumpPressed, true);
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt          Schrittweite in s
     * @param moveX       horizontale Eingabe in {@code [-1, 1]}
     * @param jumpPressed {@code true} im Frame des Tastendrucks
     * @param jumpHeld    {@code true}, solange die Sprungtaste gehalten wird (wirkt nur mit {@link #setJumpGravity})
     */
    public void step(double dt, double moveX, boolean jumpPressed, boolean jumpHeld) {
        refreshContacts();
        lockRemaining = Math.max(0.0, lockRemaining - dt);
        boolean locked = lockRemaining > 0.0;
        double input = locked ? 0.0 : Math.max(-1.0, Math.min(1.0, moveX));
        if (!locked && input != 0.0) {
            facing = input > 0.0 ? 1 : -1;
        }
        if (!locked) {
            double accel = (grounded ? cfg.groundAccel() : cfg.airAccel()) * dt;
            vx = approach(vx, input * cfg.runSpeed(), accel);
        }
        wallSliding = !grounded && wallDir != 0 && vy >= 0.0 && input * wallDir > 0.0;
        if (jumpPressed && grounded) {
            vy = -cfg.jumpSpeed();
            grounded = false;
        } else if (jumpPressed && !grounded && wallDir != 0) {
            vx = -wallDir * cfg.wallJumpSpeedX();
            vy = -cfg.wallJumpSpeedY();
            lockRemaining = cfg.wallJumpLockTime();
            facing = -wallDir;
            wallSliding = false;
        }
        double g = cfg.gravity() * (wallSliding ? cfg.wallSlideGravityScale() : 1.0);
        if (jumpGravity != null && !wallSliding) {
            g = jumpGravity.gravityAt(vy, jumpHeld, cfg.jumpSpeed());
        }
        double before = vy;
        vy = Math.min(vy + g * dt, wallSliding ? cfg.wallSlideSpeed() : cfg.maxFallSpeed());
        moveX(vx * dt);
        // Mit Sprungkurve trapezförmig integrieren, damit die Sprunghöhe nicht von der Schrittweite abhängt.
        moveY((jumpGravity == null ? vy : (before + vy) / 2.0) * dt);
        refreshContacts();
        if (grounded && vy > 0.0) {
            vy = 0.0;
        }
    }

    /**
     * Verschiebt den Körper mit Kollision, ohne Eingabe (Förderbänder, {@code #1094}).
     *
     * @param dx Versatz X
     * @param dy Versatz Y
     */
    public void carry(double dx, double dy) {
        moveX(dx);
        moveY(dy);
        refreshContacts();
    }

    private static double approach(double v, double target, double delta) {
        if (v < target) {
            return Math.min(v + delta, target);
        }
        return Math.max(v - delta, target);
    }

    private boolean blocked(double bx, double by) {
        return world.overlaps(bx, by, bx + width, by + height);
    }

    private void refreshContacts() {
        grounded = world.overlaps(x, y + height, x + width, y + height + GROUND_PROBE);
        double top = y + 1.0;
        double bottom = y + height - 1.0;
        if (world.overlaps(x + width, top, x + width + WALL_PROBE, bottom)) {
            wallDir = 1;
        } else if (world.overlaps(x - WALL_PROBE, top, x, bottom)) {
            wallDir = -1;
        } else {
            wallDir = 0;
        }
    }

    private void moveX(double dx) {
        double remaining = dx;
        while (remaining != 0.0) {
            double step = Math.signum(remaining) * Math.min(1.0, Math.abs(remaining));
            if (blocked(x + step, y)) {
                x = bisect(x, y, step, true);
                vx = 0.0;
                return;
            }
            x += step;
            remaining -= step;
        }
    }

    private void moveY(double dy) {
        double remaining = dy;
        while (remaining != 0.0) {
            double step = Math.signum(remaining) * Math.min(1.0, Math.abs(remaining));
            if (blocked(x, y + step)) {
                if (step < 0.0 && cornerCorrect(step)) {
                    y += step;
                    remaining -= step;
                    continue;
                }
                y = bisect(y, x, step, false);
                vy = 0.0;
                return;
            }
            y += step;
            remaining -= step;
        }
    }

    /** Verschiebt X um höchstens {@code cornerCorrection} Pixel, falls der Kopf danach frei steigen kann. */
    private boolean cornerCorrect(double stepUp) {
        int max = (int) Math.floor(cfg.cornerCorrection());
        for (int n = 1; n <= max; n++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                double nx = x + dir * n;
                if (!blocked(nx, y) && !blocked(nx, y + stepUp)) {
                    x = nx;
                    return true;
                }
            }
        }
        return false;
    }

    /** Fährt per Bisektion bis dicht an das Hindernis. */
    private double bisect(double pos, double other, double step, boolean horizontal) {
        double lo = 0.0;
        double hi = Math.abs(step);
        double sign = Math.signum(step);
        for (int i = 0; i < 20; i++) {
            double mid = (lo + hi) / 2.0;
            double p = pos + sign * mid;
            boolean hit = horizontal ? blocked(p, other) : blocked(other, p);
            if (hit) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return pos + sign * lo;
    }
}
