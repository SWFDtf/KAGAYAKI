package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;

/**
 * Platformer-Modul ({@code #3024}, DSL-Modul {@code physics}): deterministische Festkomma-Bewegung
 * (Milli-Einheiten, 60 Hz) mit Schwerkraft, Sprung, Boden bei {@code y = 0}, Levelgrenzen und einsammelbaren
 * Münzen. Befehle: {@code move <-1|0|1>} (horizontale Eingabe), {@code jump} (nur am Boden).
 */
public final class PlatformerSubsystem extends AbstractGenreSubsystem {

    /** Levelbreite in Milli-Einheiten. */
    public static final int LEVEL_WIDTH = 64_000;
    private static final int RUN_SPEED = 120;
    private static final int JUMP_SPEED = 420;
    private static final int GRAVITY = 18;
    private static final int COIN_SPACING = 4_000;

    private int x;
    private int y;
    private int vx;
    private int vy;
    private int coins;
    private int jumps;
    private long collectedMask;

    /** Erzeugt das Modul. */
    public PlatformerSubsystem() {
        super("platformer", "physics");
    }

    @Override
    protected void onInitialize() {
        x = 1_000;
        y = 0;
        vx = 0;
        vy = 0;
        coins = 0;
        jumps = 0;
        collectedMask = 0L;
    }

    @Override
    protected void onTick() {
        x = Math.max(0, Math.min(LEVEL_WIDTH, x + vx));
        if (y > 0 || vy > 0) {
            vy -= GRAVITY;
            y += vy;
            if (y <= 0) {
                y = 0;
                vy = 0;
            }
        }
        int slot = x / COIN_SPACING;
        boolean coinHeight = y >= 1_000 && y <= 4_000;
        if (slot < 64 && coinHeight && (collectedMask & (1L << slot)) == 0) {
            collectedMask |= 1L << slot;
            coins++;
        }
        if (collectedMask == -1L) {
            collectedMask = 0L;
        }
    }

    @Override
    protected String onExecute(String command, List<String> args) {
        switch (command) {
            case "move" -> {
                int dir = intArg(args, 0);
                if (dir < -1 || dir > 1) {
                    return "rejected:invalid_direction";
                }
                vx = dir * RUN_SPEED;
                return "ok";
            }
            case "jump" -> {
                if (y != 0) {
                    return "rejected:airborne";
                }
                vy = JUMP_SPEED;
                jumps++;
                return "ok";
            }
            default -> throw new IllegalArgumentException("Unbekannter physics-Befehl: " + command);
        }
    }

    @Override
    protected List<List<String>> onSuggest() {
        List<List<String>> out = new ArrayList<>();
        out.add(List.of("move", "1"));
        out.add(List.of("move", "-1"));
        out.add(List.of("move", "0"));
        if (y == 0) {
            out.add(List.of("jump"));
        }
        return out;
    }

    @Override
    protected void writeSnapshot(SortedMap<String, String> out) {
        out.put("pos", x + "," + y);
        out.put("vel", vx + "," + vy);
        out.put("coins", Integer.toString(coins));
        out.put("jumps", Integer.toString(jumps));
    }

    /**
     * Liefert die horizontale Position.
     *
     * @return x in Milli-Einheiten
     */
    public int x() {
        return x;
    }

    /**
     * Liefert die Höhe über dem Boden.
     *
     * @return y in Milli-Einheiten
     */
    public int y() {
        return y;
    }
}
