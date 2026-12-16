package de.swfdtf.gameplay;

import de.swfdtf.math.Rect2f;

import java.util.List;
import java.util.Objects;

/**
 * Platformer-Körper mit Coyote-Time, Jump-Buffering und variabler Sprunghöhe ({@code #3035}).
 *
 * <p>Simuliert deterministisch in festen 60-Hz-Schritten; y wächst nach unten. Zeitfenster werden in ganzen
 * Frames ausgewertet ({@code frames * 1000 <= millis * 60}), ohne Gleitkomma-Summen. Feste Körper sind
 * achsenparallele Rechtecke.</p>
 */
public final class PlatformerBody2D {

    /** Simulationsrate. */
    public static final int HZ = 60;
    /** Coyote-Time nach Verlassen einer Kante. */
    public static final int COYOTE_MILLIS = 100;
    /** Puffer für Sprungeingaben vor Bodenkontakt. */
    public static final int BUFFER_MILLIS = 120;
    /** Laufgeschwindigkeit in Einheiten je Sekunde. */
    public static final double RUN_SPEED = 180;
    /** Schwerkraft in Einheiten je Sekunde². */
    public static final double GRAVITY = 1500;
    /** Absprunggeschwindigkeit in Einheiten je Sekunde. */
    public static final double JUMP_SPEED = 480;
    /** Größte Fallgeschwindigkeit. */
    public static final double MAX_FALL = 720;
    /** Faktor, mit dem die Steiggeschwindigkeit beim Loslassen gekappt wird. */
    public static final double JUMP_CUT = 0.45;

    private static final int NEVER = Integer.MAX_VALUE;
    private static final double EPSILON = 1.0e-6;

    private final List<Rect2f> solids;
    private final double width;
    private final double height;
    private double x;
    private double y;
    private double vx;
    private double vy;
    private boolean grounded;
    private boolean coyoteArmed;
    private boolean rising;
    private int framesOffGround;
    private int framesSincePress = NEVER;

    /**
     * Erzeugt einen Körper.
     *
     * @param solids feste Rechtecke
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite ({@code > 0})
     * @param height Höhe ({@code > 0})
     */
    public PlatformerBody2D(List<Rect2f> solids, double x, double y, double width, double height) {
        this.solids = List.copyOf(Objects.requireNonNull(solids, "solids"));
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Körpergröße: " + width + "x" + height);
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.grounded = supported();
        this.coyoteArmed = grounded;
    }

    /**
     * Simuliert einen Frame.
     *
     * @param move        Laufrichtung {@code -1..1}
     * @param jumpPressed Sprungtaste wurde in diesem Frame gedrückt
     * @param jumpHeld    Sprungtaste ist gehalten
     * @return {@code true}, wenn in diesem Frame abgesprungen wurde
     */
    public boolean step(double move, boolean jumpPressed, boolean jumpHeld) {
        if (!grounded && framesOffGround < NEVER) {
            framesOffGround++;
        }
        if (framesSincePress < NEVER) {
            framesSincePress++;
        }
        if (jumpPressed) {
            framesSincePress = 0;
        }
        boolean jumped = tryJump(jumpHeld || jumpPressed);
        if (rising && !jumpHeld && vy < 0) {
            vy *= JUMP_CUT;
            rising = false;
        }
        vx = Math.max(-1, Math.min(1, move)) * RUN_SPEED;
        moveHorizontal(vx / HZ);
        vy = Math.min(MAX_FALL, vy + GRAVITY / HZ);
        moveVertical(vy / HZ);

        boolean now = vy >= 0 && supported();
        if (now) {
            framesOffGround = 0;
            coyoteArmed = true;
            rising = false;
        } else if (grounded) {
            framesOffGround = 0;
        }
        grounded = now;
        // Gepufferte Eingabe noch im Frame des Bodenkontakts auslösen.
        if (grounded && !jumped) {
            jumped = tryJump(jumpHeld);
        }
        return jumped;
    }

    /**
     * Linke Kante.
     *
     * @return x
     */
    public double x() {
        return x;
    }

    /**
     * Obere Kante.
     *
     * @return y
     */
    public double y() {
        return y;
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
     * Bodenkontakt nach dem letzten Frame.
     *
     * @return {@code true} am Boden
     */
    public boolean isGrounded() {
        return grounded;
    }

    private boolean tryJump(boolean held) {
        boolean buffered = framesSincePress != NEVER && (long) framesSincePress * 1000 <= (long) BUFFER_MILLIS * HZ;
        boolean coyote = coyoteArmed && (long) framesOffGround * 1000 <= (long) COYOTE_MILLIS * HZ;
        if (!buffered || !grounded && !coyote) {
            return false;
        }
        // Ein bereits losgelassener, gepufferter Druck ergibt einen kurzen Sprung.
        vy = held ? -JUMP_SPEED : -JUMP_SPEED * JUMP_CUT;
        rising = held;
        grounded = false;
        coyoteArmed = false;
        framesSincePress = NEVER;
        return true;
    }

    private void moveHorizontal(double dx) {
        double next = x + dx;
        for (Rect2f s : solids) {
            if (y < s.bottom() - EPSILON && y + height > s.y() + EPSILON) {
                if (dx > 0 && x + width <= s.x() + EPSILON && next + width > s.x()) {
                    next = s.x() - width;
                } else if (dx < 0 && x >= s.right() - EPSILON && next < s.right()) {
                    next = s.right();
                }
            }
        }
        x = next;
    }

    private void moveVertical(double dy) {
        double next = y + dy;
        for (Rect2f s : solids) {
            if (x < s.right() - EPSILON && x + width > s.x() + EPSILON) {
                if (dy > 0 && y + height <= s.y() + EPSILON && next + height > s.y()) {
                    next = s.y() - height;
                    vy = 0;
                } else if (dy < 0 && y >= s.bottom() - EPSILON && next < s.bottom()) {
                    next = s.bottom();
                    vy = 0;
                }
            }
        }
        y = next;
    }

    private boolean supported() {
        for (Rect2f s : solids) {
            if (x < s.right() - EPSILON && x + width > s.x() + EPSILON && Math.abs(y + height - s.y()) <= 1.0e-4) {
                return true;
            }
        }
        return false;
    }
}
