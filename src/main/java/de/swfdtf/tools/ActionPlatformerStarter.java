package de.swfdtf.tools;

import de.swfdtf.gameplay.PlatformerBody2D;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Level-Kern des Starter-Templates {@code ACTION_PLATFORMER_2D} ({@code #3034}): ein Side-Scrolling-Abschnitt aus
 * festen Bodensegmenten mit Lücken, dessen Plattform-Passagen mit {@link PlatformerBody2D} simuliert werden.
 *
 * <p>Der Lauf ist vollständig deterministisch. {@link #recordBotRun()} erzeugt einen Bot-Lauf und liefert seine
 * Sprungeingaben; {@link #replay(List)} spielt genau diese Eingaben erneut ab. Damit lässt sich jede Passage
 * reproduzierbar prüfen.</p>
 */
public final class ActionPlatformerStarter {

    /** Körperbreite in Pixeln. */
    public static final double BODY_WIDTH = 24;
    /** Körperhöhe in Pixeln. */
    public static final double BODY_HEIGHT = 32;
    /** Oberkante des Bodens. */
    public static final double GROUND_Y = 400;
    /** Höhe, unterhalb derer der Körper als gestürzt gilt. */
    public static final double DEATH_Y = 1000;
    /** Obergrenze der Frames je Lauf (60 Hz, 60 s). */
    public static final int MAX_FRAMES = 60 * 60;
    /** Frames, die die Sprungtaste nach einem Absprung gehalten wird (rund 1/3 s, bis zum Scheitelpunkt). */
    private static final int HOLD_FRAMES = 20;
    /** Rechte Kante des letzten Bodensegments. */
    public static final double LEVEL_END = 1400;

    /** Lücken zwischen den Bodensegmenten als Paare aus linker und rechter Kante. */
    private static final double[][] GAPS = {{300, 360}, {600, 670}, {1000, 1060}};

    /**
     * Ergebnis eines Laufs.
     *
     * @param x               Endposition, linke Kante
     * @param y               Endposition, obere Kante
     * @param frames          simulierte Frames
     * @param fell            {@code true}, wenn unter {@link #DEATH_Y} gestürzt
     * @param passagesCleared vollständig überquerte Lücken
     * @param jumps           Sprunghaltung je Frame (zum Replay)
     */
    public record Run(double x, double y, int frames, boolean fell, int passagesCleared, List<Boolean> jumps) {

        /** Kopiert die Sprungliste unveränderlich. */
        public Run {
            jumps = List.copyOf(jumps);
        }
    }

    /** Erzeugt den Level-Kern. */
    public ActionPlatformerStarter() {
    }

    /**
     * Liefert die festen Rechtecke des Levels (Bodensegmente).
     *
     * @return Bodensegmente
     */
    public List<Rect2f> solids() {
        List<Rect2f> out = new ArrayList<>();
        double left = 0;
        for (double[] gap : GAPS) {
            out.add(segment(left, gap[0]));
            left = gap[1];
        }
        out.add(segment(left, LEVEL_END));
        return out;
    }

    /**
     * Liefert die Anzahl der Lücken, die vollständig überquert werden müssen.
     *
     * @return Lückenzahl
     */
    public int passageCount() {
        return GAPS.length;
    }

    /**
     * Spielt einen Bot-Lauf, der vor jeder Lücke springt, und liefert seine Eingaben.
     *
     * @return Ergebnis mit aufgezeichneten Sprungeingaben
     */
    public Run recordBotRun() {
        PlatformerBody2D body = newBody();
        List<Boolean> held = new ArrayList<>();
        int holdFrames = 0;
        int cleared = 0;
        int frame = 0;
        boolean fell = false;
        boolean previous = false;
        while (frame < MAX_FRAMES && body.x() < LEVEL_END - BODY_WIDTH) {
            if (body.isGrounded() && nearGap(body.x())) {
                holdFrames = HOLD_FRAMES;
            }
            boolean now = holdFrames > 0;
            if (holdFrames > 0) {
                holdFrames--;
            }
            body.step(1, now && !previous, now);
            held.add(now);
            previous = now;
            cleared = passagesCleared(body.x());
            frame++;
            if (body.y() > DEATH_Y) {
                fell = true;
                break;
            }
        }
        return new Run(body.x(), body.y(), frame, fell, cleared, held);
    }

    /**
     * Spielt eine aufgezeichnete Sprunghalte-Folge erneut ab, ohne weitere Entscheidungen. Der Tastendruck ergibt
     * sich aus dem Wechsel von nicht gehalten zu gehalten.
     *
     * @param jumps Sprunghaltung je Frame
     * @return Ergebnis des Replays
     */
    public Run replay(List<Boolean> jumps) {
        PlatformerBody2D body = newBody();
        int cleared = 0;
        int frame = 0;
        boolean fell = false;
        boolean previous = false;
        for (boolean now : jumps) {
            body.step(1, now && !previous, now);
            previous = now;
            cleared = passagesCleared(body.x());
            frame++;
            if (body.y() > DEATH_Y) {
                fell = true;
                break;
            }
        }
        return new Run(body.x(), body.y(), frame, fell, cleared, jumps);
    }

    private static PlatformerBody2D newBody() {
        return new PlatformerBody2D(new ActionPlatformerStarter().solids(), 20, GROUND_Y - BODY_HEIGHT,
                BODY_WIDTH, BODY_HEIGHT);
    }

    private static boolean nearGap(double x) {
        for (double[] gap : GAPS) {
            double distance = gap[0] - (x + BODY_WIDTH);
            if (distance >= 0 && distance <= 30) {
                return true;
            }
        }
        return false;
    }

    private static int passagesCleared(double x) {
        int cleared = 0;
        for (double[] gap : GAPS) {
            if (x >= gap[1]) {
                cleared++;
            }
        }
        return cleared;
    }

    private static Rect2f segment(double left, double right) {
        return new Rect2f((float) left, (float) GROUND_Y, (float) (right - left), (float) (DEATH_Y - GROUND_Y));
    }
}
