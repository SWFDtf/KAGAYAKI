package de.swfdtf.world;

import de.swfdtf.math.Vec3;
import de.swfdtf.physics.PhysicsWorld;
import org.joml.Matrix4f;
import org.joml.Vector3d;

import java.util.Collection;
import java.util.Objects;
import java.util.function.IntSupplier;

/**
 * Fertige {@link OriginRebasable}-Adapter für die typischen Teilnehmer des Floating-Origin-Rebasings
 * ({@code #3823}): Entity-Positionen, Partikelpuffer, Physik-Bodies und Render-Matrizen.
 */
public final class OriginRebasers {

    private OriginRebasers() {
    }

    /**
     * Doppelt genaue lokale Entity-Positionen (die Sammlung wird bei jedem Shift durchlaufen, darf also wachsen).
     *
     * @param positions lokale Positionen
     * @return Teilnehmer
     */
    public static OriginRebasable positions(Collection<Vector3d> positions) {
        Objects.requireNonNull(positions, "positions");
        return (dx, dy, dz) -> {
            for (Vector3d p : positions) {
                p.sub(dx, dy, dz);
            }
        };
    }

    /**
     * Partikelpuffer im Format {@code x, y, z} je Partikel ({@code float}).
     *
     * @param xyz   Positionspuffer
     * @param count liefert die aktuelle Anzahl lebender Partikel
     * @return Teilnehmer
     */
    public static OriginRebasable particles(float[] xyz, IntSupplier count) {
        Objects.requireNonNull(xyz, "xyz");
        Objects.requireNonNull(count, "count");
        return (dx, dy, dz) -> {
            int n = Math.min(count.getAsInt(), xyz.length / 3);
            for (int i = 0; i < n; i++) {
                int o = i * 3;
                xyz[o] = (float) (xyz[o] - dx);
                xyz[o + 1] = (float) (xyz[o + 1] - dy);
                xyz[o + 2] = (float) (xyz[o + 2] - dz);
            }
        };
    }

    /**
     * Modell-/Weltmatrizen (Translation in {@code m30..m32}).
     *
     * @param matrices Matrizen
     * @return Teilnehmer
     */
    public static OriginRebasable matrices(Collection<Matrix4f> matrices) {
        Objects.requireNonNull(matrices, "matrices");
        return (dx, dy, dz) -> {
            for (Matrix4f m : matrices) {
                m.m30((float) (m.m30() - dx));
                m.m31((float) (m.m31() - dy));
                m.m32((float) (m.m32() - dz));
            }
        };
    }

    /**
     * Alle Starrkörper einer Physikwelt über {@link PhysicsWorld#shiftOrigin(Vec3)}.
     *
     * @param world Physikwelt
     * @return Teilnehmer
     */
    public static OriginRebasable physics(PhysicsWorld world) {
        Objects.requireNonNull(world, "world");
        return (dx, dy, dz) -> world.shiftOrigin(new Vec3(dx, dy, dz));
    }
}
