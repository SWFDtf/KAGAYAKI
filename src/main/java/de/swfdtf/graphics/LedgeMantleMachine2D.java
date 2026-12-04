package de.swfdtf.graphics;

/**
 * Ledge-Grab-, Hang- und Mantle-Bewegungsautomat ({@code #1047}) für 2D-Charaktere auf Basis von
 * {@link PlatformerMotor2D}.
 *
 * <p>Zustände: {@link State#GROUNDED}, {@link State#FALLING} (Luft, vom Motor gesteuert), {@link State#LEDGE_HANG}
 * und {@link State#MANTLING} (Position vom Automaten gesteuert). Die Kantenerkennung ist ein Doppel-Raycast in
 * Blickrichtung: ein oberer Strahl auf Kopfhöhe ({@code headMargin} über der Oberkante) muss frei sein, ein unterer
 * Strahl im Greifbereich ({@code grabBand} unter der Oberkante) muss eine Wand treffen. Die Oberfläche der Kante
 * wird danach per senkrechtem Strahl an der Wand bestimmt; zusätzlich muss oberhalb der Kante Platz zum Stehen
 * sein.</p>
 *
 * <p>Ablauf: {@code FALLING -> LEDGE_HANG} (Einhängen, Körper an die Kante geschnappt, Geschwindigkeit null),
 * Warten mindestens {@code hangMinTime}, dann Hochziehen per {@code climbPressed} nach {@code MANTLING}
 * (erst senkrecht, dann waagrecht auf die Kante, Gesamtdauer {@code mantleDuration}) und schließlich
 * {@code GROUNDED}. {@code dropPressed} lässt los und sperrt das Greifen für {@code regrabCooldown} Sekunden.
 * Alles ist deterministisch und ohne Zufall.</p>
 */
public final class LedgeMantleMachine2D {

    /** Zustände des Automaten. */
    public enum State {
        /** Auf dem Boden. */
        GROUNDED,
        /** In der Luft (Sprung oder Fall). */
        FALLING,
        /** An einer Kante eingehängt und wartend. */
        LEDGE_HANG,
        /** Zieht sich auf die Kante hoch. */
        MANTLING
    }

    /**
     * Parameter der Kantenerkennung und des Hochziehens.
     *
     * @param reach           Reichweite der Strahlen vor dem Körper in px
     * @param headMargin      Abstand des oberen Strahls über der Körperoberkante in px
     * @param grabBand        Tiefe des Greifbereichs unter der Körperoberkante in px
     * @param hangDrop        Abstand der Körperoberkante unter der Kantenoberfläche beim Hängen in px
     * @param hangMinTime     Mindestwartezeit im Hang in s
     * @param mantleDuration  Dauer des Hochziehens in s
     * @param regrabCooldown  Sperre nach dem Loslassen in s
     */
    public record Config(double reach, double headMargin, double grabBand, double hangDrop, double hangMinTime,
                         double mantleDuration, double regrabCooldown) {

        /**
         * Standardwerte.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(6.0, 2.0, 12.0, 4.0, 0.15, 0.4, 0.3);
        }
    }

    private static final double PROBE = 0.5;
    private static final double RAY_STEP = 0.5;
    private static final double RISE_FRACTION = 0.6;

    private final SolidWorld2D world;
    private final PlatformerMotor2D motor;
    private final Config cfg;
    private State state = State.FALLING;
    private double timer;
    private double cooldown;
    private double fromX;
    private double fromY;
    private double toX;
    private double toY;
    private double hangX;
    private double hangY;

    /**
     * Erzeugt den Automaten.
     *
     * @param world  Kollisionswelt (dieselbe wie die des Motors)
     * @param motor  Motor des Charakters
     * @param config Parameter
     */
    public LedgeMantleMachine2D(SolidWorld2D world, PlatformerMotor2D motor, Config config) {
        this.world = world;
        this.motor = motor;
        this.cfg = config;
    }

    /**
     * Aktueller Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt           Schrittweite in s
     * @param moveX        horizontale Eingabe
     * @param jumpPressed  Sprung im Frame des Tastendrucks
     * @param climbPressed Hochziehen im Frame des Tastendrucks (nur im Hang wirksam)
     * @param dropPressed  Loslassen im Frame des Tastendrucks (nur im Hang wirksam)
     * @return Zustand nach dem Schritt
     */
    public State update(double dt, double moveX, boolean jumpPressed, boolean climbPressed, boolean dropPressed) {
        cooldown = Math.max(0.0, cooldown - dt);
        switch (state) {
            case GROUNDED, FALLING -> {
                motor.step(dt, moveX, jumpPressed);
                state = motor.isGrounded() ? State.GROUNDED : State.FALLING;
                if (state == State.FALLING && motor.vy() >= 0.0 && cooldown == 0.0) {
                    tryGrab();
                }
            }
            case LEDGE_HANG -> {
                timer += dt;
                if (dropPressed) {
                    cooldown = cfg.regrabCooldown();
                    state = State.FALLING;
                } else if (climbPressed && timer >= cfg.hangMinTime()) {
                    fromX = motor.x();
                    fromY = motor.y();
                    timer = 0.0;
                    state = State.MANTLING;
                }
            }
            case MANTLING -> {
                timer += dt;
                double t = Math.min(1.0, timer / cfg.mantleDuration());
                double px;
                double py;
                if (t < RISE_FRACTION) {
                    px = fromX;
                    py = fromY + (toY - fromY) * (t / RISE_FRACTION);
                } else {
                    px = fromX + (toX - fromX) * ((t - RISE_FRACTION) / (1.0 - RISE_FRACTION));
                    py = toY;
                }
                motor.setPosition(px, py);
                if (t >= 1.0) {
                    motor.setPosition(toX, toY);
                    state = State.GROUNDED;
                }
            }
            default -> throw new IllegalStateException("Unbekannter Zustand " + state);
        }
        return state;
    }

    private void tryGrab() {
        int dir = motor.facing();
        double w = motor.width();
        double h = motor.height();
        double top = motor.y();
        double front = dir > 0 ? motor.x() + w : motor.x();
        double upperY = top - cfg.headMargin();
        if (rayX(front, upperY, dir) >= 0.0) {
            return;
        }
        double wallDist = rayX(front, top + cfg.grabBand(), dir);
        if (wallDist < 0.0) {
            return;
        }
        double wallX = front + dir * wallDist;
        double probeX = wallX + dir * 1.0;
        double ledgeY = Double.NaN;
        for (double yy = upperY; yy <= top + cfg.grabBand(); yy += RAY_STEP) {
            if (solid(probeX, yy)) {
                ledgeY = refineSurface(probeX, yy - RAY_STEP, yy);
                break;
            }
        }
        if (Double.isNaN(ledgeY) || ledgeY <= upperY + RAY_STEP) {
            return;
        }
        double standX = dir > 0 ? wallX : wallX - w;
        double standY = ledgeY - h;
        if (world.overlaps(standX, standY - 0.01, standX + w, standY + h - 0.01)) {
            return;
        }
        double snapX = dir > 0 ? wallX - w : wallX;
        double snapY = ledgeY + cfg.hangDrop();
        motor.setPosition(snapX, snapY);
        hangX = snapX;
        hangY = snapY;
        toX = standX;
        toY = standY;
        timer = 0.0;
        state = State.LEDGE_HANG;
    }

    /** Bisektion der Oberfläche zwischen einem freien ({@code free}) und einem festen ({@code hit}) Y. */
    private double refineSurface(double px, double free, double hit) {
        double lo = free;
        double hi = hit;
        for (int i = 0; i < 30; i++) {
            double mid = (lo + hi) / 2.0;
            if (world.overlaps(px - PROBE / 2.0, mid, px + PROBE / 2.0, mid + 1e-6)) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return lo;
    }

    /** Strahl in X-Richtung; liefert die Distanz zum ersten festen Punkt oder {@code -1}. */
    private double rayX(double startX, double y, int dir) {
        for (double d = 0.0; d <= cfg.reach(); d += RAY_STEP) {
            if (solid(startX + dir * d, y)) {
                return d;
            }
        }
        return -1.0;
    }

    private boolean solid(double px, double py) {
        return world.overlaps(px - PROBE / 2.0, py - PROBE / 2.0, px + PROBE / 2.0, py + PROBE / 2.0);
    }

    /**
     * Hang-Position (Körper-Oberkante links) der letzten erkannten Kante.
     *
     * @return {@code {x, y}}
     */
    public double[] hangPosition() {
        return new double[] {hangX, hangY};
    }

    /**
     * Zielposition (Körper-Oberkante links) des Hochziehens auf die Kante.
     *
     * @return {@code {x, y}}
     */
    public double[] mantleTarget() {
        return new double[] {toX, toY};
    }
}
