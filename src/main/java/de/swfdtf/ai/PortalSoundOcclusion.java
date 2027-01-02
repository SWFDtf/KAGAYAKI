package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Schall nimmt den leisesten Weg: gerade durch die Wände oder um sie herum durch offene Türen ({@code #4472}). Der
 * Umweg kostet die zusätzliche Entfernungsdämpfung {@code 20·log10(Weg/Luftlinie)}.
 */
public final class PortalSoundOcclusion implements SoundOcclusion {

    private static final double DOOR_LOSS_DB = 1.0;

    private final SoundOcclusion walls;
    private final List<Door> doors = new ArrayList<>();

    /** Eine Öffnung, die offen oder geschlossen sein kann. */
    public static final class Door {
        private final double x;
        private final double y;
        private final double z;
        private boolean open;

        private Door(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        /**
         * Öffnet oder schließt die Tür.
         *
         * @param value {@code true} = offen
         */
        public void setOpen(boolean value) {
            this.open = value;
        }
    }

    /**
     * Portale über einer Wandgeometrie.
     *
     * @param walls Dämpfung der geraden Strecke
     */
    public PortalSoundOcclusion(SoundOcclusion walls) {
        this.walls = Objects.requireNonNull(walls, "walls");
    }

    /**
     * Neue, offene Tür.
     *
     * @param x Mitte x
     * @param y Mitte y
     * @param z Mitte z
     * @return Tür
     */
    public Door addDoor(double x, double y, double z) {
        Door door = new Door(x, y, z);
        door.open = true;
        doors.add(door);
        return door;
    }

    @Override
    public double lossDb(double sx, double sy, double sz, double lx, double ly, double lz) {
        double direct = Math.max(1e-6, Math.sqrt(square(lx - sx) + square(ly - sy) + square(lz - sz)));
        double through = walls.lossDb(sx, sy, sz, lx, ly, lz);
        int n = doors.size();
        double[] loss = new double[n];
        double[] length = new double[n];
        boolean[] done = new boolean[n];
        Arrays.fill(loss, Double.MAX_VALUE);
        for (int i = 0; i < n; i++) {
            Door d = doors.get(i);
            if (d.open) {
                loss[i] = walls.lossDb(sx, sy, sz, d.x, d.y, d.z) + DOOR_LOSS_DB;
                length[i] = Math.sqrt(square(d.x - sx) + square(d.y - sy) + square(d.z - sz));
            }
        }
        double best = through;
        while (true) {
            int i = -1;
            for (int k = 0; k < n; k++) {
                if (!done[k] && loss[k] < Double.MAX_VALUE && (i < 0 || loss[k] < loss[i])) {
                    i = k;
                }
            }
            if (i < 0 || loss[i] >= best) {
                return best;
            }
            done[i] = true;
            Door from = doors.get(i);
            double last = Math.sqrt(square(lx - from.x) + square(ly - from.y) + square(lz - from.z));
            best = Math.min(best, loss[i] + walls.lossDb(from.x, from.y, from.z, lx, ly, lz)
                    + Math.max(0, 20 * Math.log10((length[i] + last) / direct)));
            for (int k = 0; k < n; k++) {
                Door to = doors.get(k);
                if (done[k] || !to.open) {
                    continue;
                }
                double next = loss[i] + walls.lossDb(from.x, from.y, from.z, to.x, to.y, to.z) + DOOR_LOSS_DB;
                if (next < loss[k]) {
                    loss[k] = next;
                    length[k] = length[i]
                            + Math.sqrt(square(to.x - from.x) + square(to.y - from.y) + square(to.z - from.z));
                }
            }
        }
    }

    private static double square(double v) {
        return v * v;
    }
}
