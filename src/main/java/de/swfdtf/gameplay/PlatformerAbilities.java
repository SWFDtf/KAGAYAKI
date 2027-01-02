package de.swfdtf.gameplay;

import de.swfdtf.math.Rect2f;

import java.util.List;
import java.util.Objects;

/**
 * Erweiterte Platformer-Fähigkeiten für {@code ACTION_PLATFORMER_2D} ({@code #3061}): ergänzt die
 * 60-Hz-Basissprung-Physik ({@link PlatformerBody2D}) um kontrolliertes Wall-Sliding, Wall-Jump mit Abstoßimpuls
 * und einen 8-Wege-Air-Dash mit Cooldown-Anzeige. Der Dash ignoriert während 150 ms (9 Frames bei 60 Hz) die
 * Schwerkraft vollständig und stellt danach den Bewegungsimpuls sauber wieder her. Optional bindet er
 * {@link OneWayTileCollider} ({@code #3062}) und {@link CombatJuiceController} ({@code #3063}) ein.
 * Nicht thread-sicher.
 */
public final class PlatformerAbilities {

    /** Simulationsrate in Hz. */
    public static final int HZ = PlatformerBody2D.HZ;
    /** Dash-Dauer in Millisekunden (9 Frames bei 60 Hz, schwerkraftfrei). */
    public static final int DASH_DURATION_MILLIS = 150;
    /** Dash-Abklingzeit in Millisekunden (30 Frames bei 60 Hz). */
    public static final int DASH_COOLDOWN_MILLIS = 500;
    /** Dash-Geschwindigkeit in Einheiten je Sekunde. */
    public static final double DASH_SPEED = 540.0;
    /** Maximale Fallgeschwindigkeit beim Wandgleiten. */
    public static final double WALL_SLIDE_MAX_FALL = 120.0;
    /** Horizontale Abstoßgeschwindigkeit beim Wall-Jump. */
    public static final double WALL_JUMP_SPEED_X = 260.0;
    /** Vertikale Absprunggeschwindigkeit beim Wall-Jump. */
    public static final double WALL_JUMP_SPEED_Y = 460.0;
    /** Kulanzzeit nach Wandkontakt für Wall-Jumps in Millisekunden. */
    public static final int WALL_COYOTE_MILLIS = 80;

    private static final int DASH_FRAMES = (DASH_DURATION_MILLIS * HZ) / 1000;
    private static final int DASH_COOLDOWN_FRAMES = (DASH_COOLDOWN_MILLIS * HZ) / 1000;
    private static final int WALL_JUMP_LOCK_FRAMES = 6;
    private static final double INV_SQRT2 = 1.0 / Math.sqrt(2.0);
    private static final int NEVER = Integer.MAX_VALUE;
    private static final double EPSILON = 1.0e-4;

    /**
     * Eingabe für einen 60-Hz-Simulationsschritt.
     *
     * @param moveX       horizontale Eingabe ({@code -1..1})
     * @param moveY       vertikale Eingabe ({@code -1..1}, negativ = oben, positiv = unten)
     * @param jumpPressed Sprungtaste wurde in diesem Frame neu gedrückt
     * @param jumpHeld    Sprungtaste ist gehalten
     * @param dashPressed Dash-Taste wurde in diesem Frame neu gedrückt
     * @param downHeld    Runter-Taste ist gehalten (für {@code Down + Jump} auf Einweg-Plattformen)
     */
    public record Input(
            double moveX,
            double moveY,
            boolean jumpPressed,
            boolean jumpHeld,
            boolean dashPressed,
            boolean downHeld
    ) {
        /**
         * Kurzform für horizontales Laufen und Springen ohne Dash oder Absteigen.
         *
         * @param moveX       horizontale Eingabe ({@code -1..1})
         * @param jumpPressed Sprung gedrückt
         * @param jumpHeld    Sprung gehalten
         * @return Eingabeobjekt
         */
        public static Input of(double moveX, boolean jumpPressed, boolean jumpHeld) {
            return new Input(moveX, 0.0, jumpPressed, jumpHeld, false, false);
        }
    }

    /**
     * Ereignisse eines simulierten Frames.
     *
     * @param jumped         normaler Sprung ausgelöst
     * @param wallJumped     Wall-Jump ausgelöst
     * @param dashed         8-Wege-Dash ausgelöst
     * @param droppedThrough Abstieg durch eine Einweg-Plattform gestartet
     * @param hitstopFrozen  {@code true}, wenn Hitstop den Frame eingefroren hat
     */
    public record StepEvent(
            boolean jumped,
            boolean wallJumped,
            boolean dashed,
            boolean droppedThrough,
            boolean hitstopFrozen
    ) {
    }

    private final List<Rect2f> solids;
    private final OneWayTileCollider oneWayCollider;
    private final CombatJuiceController combatJuice;
    private final double width;
    private final double height;

    private double x;
    private double y;
    private double vx;
    private double vy;
    private int facing = 1;
    private boolean grounded;
    private boolean groundedOnOneWay;
    private boolean coyoteArmed;
    private boolean rising;
    private int framesOffGround;
    private int framesSincePress = NEVER;

    private int wallSide;
    private int lastWallSide;
    private int framesOffWall = NEVER;
    private boolean wallSliding;
    private int wallJumpLockFrames;

    private boolean dashing;
    private int dashFramesRemaining;
    private int dashCooldownFrames;
    private double dashDirX;
    private double dashDirY;
    private boolean airDashAvailable = true;
    private int dropThroughFrames;

    /**
     * Erzeugt den erweiterten Platformer-Körper ohne optionale Zusatz-Collider.
     *
     * @param solids feste Rechtecke
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite ({@code > 0})
     * @param height Höhe ({@code > 0})
     */
    public PlatformerAbilities(List<Rect2f> solids, double x, double y, double width, double height) {
        this(solids, null, null, x, y, width, height);
    }

    /**
     * Erzeugt den erweiterten Platformer-Körper mit optionalem {@link OneWayTileCollider} und
     * {@link CombatJuiceController}.
     *
     * @param solids         feste Rechtecke
     * @param oneWayCollider Einweg-Plattformen und zerbrechliche Blöcke (optional {@code null})
     * @param combatJuice    Hitstop-/Knockback-/I-Frame-Controller (optional {@code null})
     * @param x              linke Kante
     * @param y              obere Kante
     * @param width          Breite ({@code > 0})
     * @param height         Höhe ({@code > 0})
     */
    public PlatformerAbilities(
            List<Rect2f> solids,
            OneWayTileCollider oneWayCollider,
            CombatJuiceController combatJuice,
            double x,
            double y,
            double width,
            double height
    ) {
        this.solids = List.copyOf(Objects.requireNonNull(solids, "solids"));
        this.oneWayCollider = oneWayCollider;
        this.combatJuice = combatJuice;
        if (width <= 0.0 || height <= 0.0) {
            throw new IllegalArgumentException("Körpergröße: " + width + "x" + height);
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        refreshGroundSupport();
        this.coyoteArmed = this.grounded;
        this.wallSide = detectWallSide();
    }

    /**
     * Simuliert einen 60-Hz-Frame inklusive Wall-Slide, Wall-Jump, 8-Wege-Dash, Einweg-Plattformen und
     * optionalem Hitstop/Knockback.
     *
     * @param input Frame-Eingabe
     * @return ausgelöste Ereignisse
     */
    public StepEvent step(Input input) {
        Objects.requireNonNull(input, "input");
        if (combatJuice != null) {
            if (!combatJuice.stepFrame()) {
                return new StepEvent(false, false, false, false, true);
            }
            if (combatJuice.consumePendingKnockback()) {
                vx = combatJuice.knockbackVx();
                vy = combatJuice.knockbackVy();
                wallJumpLockFrames = WALL_JUMP_LOCK_FRAMES;
                grounded = false;
                groundedOnOneWay = false;
                dashing = false;
                dashFramesRemaining = 0;
                rising = false;
                wallSliding = false;
            }
        }

        if (dashCooldownFrames > 0) {
            dashCooldownFrames--;
        }
        if (wallJumpLockFrames > 0) {
            wallJumpLockFrames--;
        }
        if (dropThroughFrames > 0) {
            dropThroughFrames--;
        }
        if (input.moveX() > 0.1) {
            facing = 1;
        } else if (input.moveX() < -0.1) {
            facing = -1;
        }

        if (!grounded && framesOffGround < NEVER) {
            framesOffGround++;
        }
        if (framesSincePress < NEVER) {
            framesSincePress++;
        }
        if (wallSide == 0 && framesOffWall < NEVER) {
            framesOffWall++;
        }

        boolean droppedThrough = false;
        if (input.jumpPressed()) {
            if (input.downHeld() && groundedOnOneWay && oneWayCollider != null) {
                dropThroughFrames = OneWayTileCollider.DROP_THROUGH_FRAMES;
                grounded = false;
                groundedOnOneWay = false;
                coyoteArmed = false;
                vy = Math.max(vy, 60.0);
                droppedThrough = true;
            } else {
                framesSincePress = 0;
            }
        }

        // 8-Wege-Dash starten
        boolean dashed = false;
        if (input.dashPressed() && canDash()) {
            startDash(input.moveX(), input.moveY());
            dashed = true;
        }

        boolean jumped = false;
        boolean wallJumped = false;

        if (dashing) {
            // Während 150 ms (9 Frames) ignoriert der Dash die Schwerkraft vollständig.
            vx = dashDirX * DASH_SPEED;
            vy = dashDirY * DASH_SPEED;
            moveHorizontal(vx / HZ, true);
            moveVertical(vy / HZ);
            dashFramesRemaining--;
            if (dashFramesRemaining <= 0) {
                dashing = false;
                restorePostDashMomentum();
            }
        } else {
            if (!droppedThrough) {
                if (tryWallJump(input.jumpPressed(), input.jumpHeld())) {
                    wallJumped = true;
                } else if (tryJump(input.jumpHeld() || input.jumpPressed())) {
                    jumped = true;
                }
            }
            if (rising && !input.jumpHeld() && vy < 0.0) {
                vy *= PlatformerBody2D.JUMP_CUT;
                rising = false;
            }
            if (wallJumpLockFrames == 0) {
                double clampedMove = Math.max(-1.0, Math.min(1.0, input.moveX()));
                vx = clampedMove * PlatformerBody2D.RUN_SPEED;
            }
            moveHorizontal(vx / HZ, false);

            wallSide = detectWallSide();
            if (wallSide != 0) {
                lastWallSide = wallSide;
                framesOffWall = 0;
            }
            wallSliding = !grounded && wallSide != 0 && vy > 0.0 && input.moveX() * wallSide > 0.0;
            if (wallSliding) {
                airDashAvailable = true;
            }

            double maxFall = wallSliding ? WALL_SLIDE_MAX_FALL : PlatformerBody2D.MAX_FALL;
            vy = Math.min(maxFall, vy + PlatformerBody2D.GRAVITY / HZ);
            moveVertical(vy / HZ);
        }

        boolean wasGrounded = grounded;
        refreshGroundSupport();
        if (grounded) {
            framesOffGround = 0;
            coyoteArmed = true;
            rising = false;
            airDashAvailable = true;
            wallSliding = false;
        } else if (wasGrounded) {
            framesOffGround = 0;
        }
        wallSide = detectWallSide();
        if (wallSide != 0) {
            lastWallSide = wallSide;
            framesOffWall = 0;
        }
        if (grounded && !jumped && !wallJumped && !dashing && !droppedThrough) {
            jumped = tryJump(input.jumpHeld());
        }

        return new StepEvent(jumped, wallJumped, dashed, droppedThrough, false);
    }

    /**
     * Linke Körperkante.
     *
     * @return x
     */
    public double x() {
        return x;
    }

    /**
     * Obere Körperkante.
     *
     * @return y
     */
    public double y() {
        return y;
    }

    /**
     * Horizontale Geschwindigkeit.
     *
     * @return vx
     */
    public double vx() {
        return vx;
    }

    /**
     * Vertikale Geschwindigkeit (negativ = steigend).
     *
     * @return vy
     */
    public double vy() {
        return vy;
    }

    /**
     * Blickrichtung ({@code -1} links, {@code +1} rechts).
     *
     * @return Blickrichtung
     */
    public int facing() {
        return facing;
    }

    /**
     * Gibt an, ob der Körper am Boden oder auf einer Plattform steht.
     *
     * @return {@code true} bei Bodenkontakt
     */
    public boolean isGrounded() {
        return grounded;
    }

    /**
     * Gibt an, ob der Körper aktuell kontrolliert an einer Wand gleitet.
     *
     * @return {@code true} beim Wall-Slide
     */
    public boolean isWallSliding() {
        return wallSliding;
    }

    /**
     * Liefert die aktuell berührte Wandseite ({@code -1} links, {@code 0} keine, {@code +1} rechts).
     *
     * @return Wandseite
     */
    public int wallSide() {
        return wallSide;
    }

    /**
     * Gibt an, ob der 8-Wege-Dash gerade aktiv ist.
     *
     * @return {@code true} während des 150-ms-Dashs
     */
    public boolean isDashing() {
        return dashing;
    }

    /**
     * Verbleibende aktive Dash-Dauer in Millisekunden.
     *
     * @return Restdauer in ms
     */
    public int dashRemainingMillis() {
        return (dashFramesRemaining * 1000) / HZ;
    }

    /**
     * Verbleibende Dash-Abklingzeit in Millisekunden für die Cooldown-Anzeige.
     *
     * @return verbleibender Cooldown in ms ({@code 0} = bereit)
     */
    public int dashCooldownRemainingMillis() {
        return (dashCooldownFrames * 1000) / HZ;
    }

    /**
     * Normierter Cooldown-Fortschritt ({@code 0.0} = bereit, {@code 1.0} = voller Cooldown).
     *
     * @return Wert im Intervall {@code [0.0, 1.0]}
     */
    public double dashCooldownRatio() {
        return dashCooldownFrames / (double) DASH_COOLDOWN_FRAMES;
    }

    /**
     * Prüft, ob ein neuer Dash ausgelöst werden kann.
     *
     * @return {@code true}, wenn Cooldown abgelaufen und Boden- oder Luft-Dash verfügbar ist
     */
    public boolean canDash() {
        return !dashing && dashCooldownFrames == 0 && (grounded || airDashAvailable);
    }

    private void startDash(double moveX, double moveY) {
        int qx = moveX > 0.2 ? 1 : moveX < -0.2 ? -1 : 0;
        int qy = moveY > 0.2 ? 1 : moveY < -0.2 ? -1 : 0;
        if (qx == 0 && qy == 0) {
            qx = facing;
        }
        double scale = (qx != 0 && qy != 0) ? INV_SQRT2 : 1.0;
        dashDirX = qx * scale;
        dashDirY = qy * scale;
        if (qx != 0) {
            facing = qx;
        }
        dashing = true;
        dashFramesRemaining = DASH_FRAMES;
        dashCooldownFrames = DASH_COOLDOWN_FRAMES;
        rising = false;
        wallSliding = false;
        if (!grounded) {
            airDashAvailable = false;
        }
    }

    /** Stellt nach dem 150-ms-Dash den Bewegungsimpuls sauber und ohne Überschwinger wieder her. */
    private void restorePostDashMomentum() {
        vx = Math.clamp(vx * 0.35, -PlatformerBody2D.RUN_SPEED, PlatformerBody2D.RUN_SPEED);
        if (vy < 0.0) {
            vy = Math.max(vy * 0.40, -PlatformerBody2D.JUMP_SPEED * 0.45);
        } else if (vy > 0.0) {
            vy = Math.min(vy * 0.35, PlatformerBody2D.MAX_FALL * 0.35);
        }
    }

    private boolean tryWallJump(boolean jumpPressed, boolean jumpHeld) {
        if (!jumpPressed || grounded) {
            return false;
        }
        int activeWall = wallSide != 0 ? wallSide : lastWallSide;
        boolean wallCoyote = activeWall != 0 && (wallSide != 0
                || (framesOffWall != NEVER && (long) framesOffWall * 1000L <= (long) WALL_COYOTE_MILLIS * HZ));
        if (!wallCoyote) {
            return false;
        }
        vx = -activeWall * WALL_JUMP_SPEED_X;
        vy = -WALL_JUMP_SPEED_Y;
        facing = -activeWall;
        wallJumpLockFrames = WALL_JUMP_LOCK_FRAMES;
        wallSliding = false;
        rising = jumpHeld;
        coyoteArmed = false;
        framesSincePress = NEVER;
        framesOffWall = NEVER;
        airDashAvailable = true;
        return true;
    }

    private boolean tryJump(boolean held) {
        boolean buffered = framesSincePress != NEVER
                && (long) framesSincePress * 1000L <= (long) PlatformerBody2D.BUFFER_MILLIS * HZ;
        boolean coyote = coyoteArmed
                && (long) framesOffGround * 1000L <= (long) PlatformerBody2D.COYOTE_MILLIS * HZ;
        if (!buffered || (!grounded && !coyote)) {
            return false;
        }
        vy = held ? -PlatformerBody2D.JUMP_SPEED : -PlatformerBody2D.JUMP_SPEED * PlatformerBody2D.JUMP_CUT;
        rising = held;
        grounded = false;
        groundedOnOneWay = false;
        coyoteArmed = false;
        framesSincePress = NEVER;
        return true;
    }

    private void moveHorizontal(double dx, boolean breakOnHit) {
        double prevX = x;
        double next = x + dx;
        for (Rect2f s : solids) {
            if (y < s.bottom() - EPSILON && y + height > s.y() + EPSILON) {
                if (dx > 0.0 && prevX + width <= s.x() + EPSILON && next + width > s.x()) {
                    next = s.x() - width;
                    vx = 0.0;
                } else if (dx < 0.0 && prevX >= s.right() - EPSILON && next < s.right()) {
                    next = s.right();
                    vx = 0.0;
                }
            }
        }
        if (oneWayCollider != null) {
            next = oneWayCollider.resolveHorizontalBreakables(prevX, next, y, width, height, breakOnHit);
        }
        x = next;
    }

    private void moveVertical(double dy) {
        double prevY = y;
        double next = y + dy;
        double nextVy = vy;
        for (Rect2f s : solids) {
            if (x < s.right() - EPSILON && x + width > s.x() + EPSILON) {
                if (dy > 0.0 && prevY + height <= s.y() + EPSILON && next + height > s.y()) {
                    next = s.y() - height;
                    nextVy = 0.0;
                } else if (dy < 0.0 && prevY >= s.bottom() - EPSILON && next < s.bottom()) {
                    next = s.bottom();
                    nextVy = 0.0;
                }
            }
        }
        if (oneWayCollider != null) {
            OneWayTileCollider.VerticalResolution res = oneWayCollider.resolveVertical(
                    x, prevY, next, width, height, vy, dropThroughFrames > 0);
            if (res.landed() || res.y() != next) {
                next = res.y();
                nextVy = res.vy();
            }
        }
        y = next;
        vy = nextVy;
    }

    private void refreshGroundSupport() {
        boolean onSolid = vy >= 0.0 && supportedBySolid();
        boolean onBreakable = vy >= 0.0 && oneWayCollider != null
                && oneWayCollider.isSupportedOnBreakable(x, y, width, height);
        boolean onOneWay = vy >= 0.0 && oneWayCollider != null
                && oneWayCollider.isSupportedOnOneWay(x, y, width, height, dropThroughFrames > 0);
        groundedOnOneWay = onOneWay && !onSolid && !onBreakable;
        grounded = onSolid || onBreakable || onOneWay;
    }

    private boolean supportedBySolid() {
        for (Rect2f s : solids) {
            if (x < s.right() - EPSILON && x + width > s.x() + EPSILON
                    && Math.abs(y + height - s.y()) <= EPSILON) {
                return true;
            }
        }
        return false;
    }

    private int detectWallSide() {
        for (Rect2f s : solids) {
            if (y < s.bottom() - EPSILON && y + height > s.y() + EPSILON) {
                if (Math.abs((x + width) - s.x()) <= EPSILON) {
                    return 1;
                }
                if (Math.abs(x - s.right()) <= EPSILON) {
                    return -1;
                }
            }
        }
        return 0;
    }
}
