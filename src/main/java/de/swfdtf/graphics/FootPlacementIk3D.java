package de.swfdtf.graphics;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Analytische Zwei-Knochen-Fuß-IK auf unebenem Boden in 3D ({@code #1687}).
 *
 * <p>Je Bein wird der Boden unter dem Fuß abgetastet. Das Becken sinkt so weit, dass beide Knöchel erreichbar
 * sind; Hüfte, Knie und Knöchel erhalten Rotationen, die Sohle liegt entlang der Bodennormale auf.
 * Bind-Richtung der Knochen ist {@code -Y}, das Knie beugt nach {@code +Z}.</p>
 */
public final class FootPlacementIk3D {

    /** Bodenabtastung (Vertikal-Raycast). */
    @FunctionalInterface
    public interface Ground {
        /**
         * Trifft den Boden unter einem Punkt.
         *
         * @param x Welt X
         * @param z Welt Z
         * @return Trefferhöhe und Normale
         */
        Hit cast(double x, double z);
    }

    /**
     * Bodentreffer.
     *
     * @param y Höhe
     * @param normal Flächennormale
     */
    public record Hit(double y, Vector3d normal) {
    }

    /**
     * Gelöstes Bein; Rotationen lokal zum jeweiligen Elternknochen.
     *
     * @param hip Hüftrotation
     * @param knee Knierotation
     * @param ankle Knöchelrotation
     */
    public record Leg(Quaterniond hip, Quaterniond knee, Quaterniond ankle) {
    }

    /**
     * Ergebnis für beide Beine.
     *
     * @param pelvisOffset Absenkung des Beckens ({@code <= 0})
     * @param left linkes Bein
     * @param right rechtes Bein
     */
    public record Result(double pelvisOffset, Leg left, Leg right) {
    }

    private final double thigh;
    private final double shin;
    private final double ankleHeight;

    /**
     * Erzeugt den Löser.
     *
     * @param thigh Oberschenkellänge in Metern
     * @param shin Unterschenkellänge in Metern
     * @param ankleHeight Abstand Knöchel zu Sohle
     */
    public FootPlacementIk3D(double thigh, double shin, double ankleHeight) {
        if (!(thigh > 0) || !(shin > 0) || ankleHeight < 0) {
            throw new IllegalArgumentException("Beinmaße müssen positiv sein");
        }
        this.thigh = thigh;
        this.shin = shin;
        this.ankleHeight = ankleHeight;
    }

    /**
     * Setzt beide Füße auf den Boden.
     *
     * @param leftHip Position der linken Hüfte aus der Animation
     * @param rightHip Position der rechten Hüfte
     * @param ground Bodenabtastung an den Hüft-Koordinaten
     * @return Beckenversatz und Beinrotationen
     */
    public Result solve(Vector3d leftHip, Vector3d rightHip, Ground ground) {
        Vector3d left = target(leftHip, ground);
        Vector3d right = target(rightHip, ground);
        double offset = Math.min(0, Math.min(drop(leftHip, left), drop(rightHip, right)));
        return new Result(offset,
                leg(new Vector3d(leftHip).add(0, offset, 0), left, ground.cast(leftHip.x, leftHip.z)),
                leg(new Vector3d(rightHip).add(0, offset, 0), right, ground.cast(rightHip.x, rightHip.z)));
    }

    private Vector3d target(Vector3d hip, Ground ground) {
        Hit hit = ground.cast(hip.x, hip.z);
        return new Vector3d(hit.normal()).normalize().mul(ankleHeight).add(hip.x, hit.y(), hip.z);
    }

    private double drop(Vector3d hip, Vector3d target) {
        double reach = (thigh + shin) * 0.999;
        double dx = target.x - hip.x;
        double dz = target.z - hip.z;
        return target.y + Math.sqrt(Math.max(0, reach * reach - dx * dx - dz * dz)) - hip.y;
    }

    private Leg leg(Vector3d hip, Vector3d target, Hit hit) {
        Vector3d to = new Vector3d(target).sub(hip);
        double distance = Math.clamp(to.length(), Math.abs(thigh - shin) + 1e-6, thigh + shin - 1e-9);
        Vector3d axis = to.normalize(new Vector3d());
        double cos = (thigh * thigh + distance * distance - shin * shin) / (2 * thigh * distance);
        double sin = Math.sqrt(Math.max(0, 1 - cos * cos));
        Vector3d pole = new Vector3d(0, 0, 1);
        pole.sub(new Vector3d(axis).mul(pole.dot(axis))).normalize();
        Vector3d thighDir = new Vector3d(axis).mul(cos).add(pole.mul(sin));
        Vector3d knee = new Vector3d(thighDir).mul(thigh).add(hip);
        Vector3d shinDir = new Vector3d(target).sub(knee).normalize();
        Quaterniond hipQ = new Quaterniond().rotationTo(new Vector3d(0, -1, 0), thighDir);
        Quaterniond shinQ = new Quaterniond().rotationTo(new Vector3d(0, -1, 0), shinDir);
        Quaterniond footQ = new Quaterniond().rotationTo(new Vector3d(0, 1, 0),
                new Vector3d(hit.normal()).normalize());
        return new Leg(hipQ, new Quaterniond(hipQ).conjugate().mul(shinQ),
                new Quaterniond(shinQ).conjugate().mul(footQ));
    }
}
