package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;

/**
 * Erzeugt glatte Schwert- und Waffen-Trails zwischen zwei Bone-Sockets per Catmull-Rom-Unterteilung
 * ({@code #4952}).
 *
 * <p>Bei schnellen Bewegungen (z. B. 1 Schlag pro 100 ms) werden die Basis- und Spitzen-Spuren zwischen den
 * aufgezeichneten Key-Samples kubisch interpoliert, sodass keine eckigen Segmente entstehen.</p>
 */
public final class BoneTrailRenderer {

    /**
     * Zeitgestempeltes Socket-Paar an Basis und Spitze einer Waffe.
     *
     * @param timeSeconds Zeitstempel in Sekunden
     * @param bx Basis X
     * @param by Basis Y
     * @param bz Basis Z
     * @param tx Spitze X
     * @param ty Spitze Y
     * @param tz Spitze Z
     */
    public record SocketSample(float timeSeconds, float bx, float by, float bz, float tx, float ty, float tz) {
    }

    /**
     * Erzeugter Ribbon-Punkt mit Basis-, Spitzen-Position und normierter U-Koordinate.
     *
     * @param bx Basis X
     * @param by Basis Y
     * @param bz Basis Z
     * @param tx Spitze X
     * @param ty Spitze Y
     * @param tz Spitze Z
     * @param u Laufkoordinate in {@code [0, 1]}
     */
    public record RibbonSlice(float bx, float by, float bz, float tx, float ty, float tz, float u) {
    }

    private final int subdivisionsPerSegment;
    private final List<SocketSample> samples = new ArrayList<>();

    /**
     * Erzeugt einen Trail-Renderer mit 8 Unterteilungen je Segment.
     */
    public BoneTrailRenderer() {
        this(8);
    }

    /**
     * Erzeugt einen Trail-Renderer mit wählbarer Catmull-Rom-Unterteilung.
     *
     * @param subdivisionsPerSegment Teilsegmente zwischen zwei Key-Samples (&ge; 1)
     */
    public BoneTrailRenderer(int subdivisionsPerSegment) {
        if (subdivisionsPerSegment < 1) {
            throw new IllegalArgumentException("subdivisionsPerSegment muss >= 1 sein");
        }
        this.subdivisionsPerSegment = subdivisionsPerSegment;
    }

    /**
     * Zeichnet ein neues Socket-Paar auf.
     *
     * @param timeSeconds Zeitstempel in Sekunden
     * @param bx Basis X
     * @param by Basis Y
     * @param bz Basis Z
     * @param tx Spitze X
     * @param ty Spitze Y
     * @param tz Spitze Z
     */
    public void addSample(float timeSeconds, float bx, float by, float bz, float tx, float ty, float tz) {
        samples.add(new SocketSample(timeSeconds, bx, by, bz, tx, ty, tz));
    }

    /**
     * Entfernt alle aufgezeichneten Samples.
     */
    public void clear() {
        samples.clear();
    }

    /**
     * Erzeugt den unterteilten Catmull-Rom-Ribbon-Streifen über alle aufgezeichneten Samples.
     *
     * @return geordnete Liste von {@link RibbonSlice}-Querschnitten
     */
    public List<RibbonSlice> buildRibbon() {
        int n = samples.size();
        if (n < 2) {
            return List.of();
        }
        int totalSteps = (n - 1) * subdivisionsPerSegment;
        List<RibbonSlice> out = new ArrayList<>(totalSteps + 1);
        int stepIndex = 0;
        for (int i = 0; i < n - 1; i++) {
            SocketSample p1 = samples.get(i);
            SocketSample p2 = samples.get(i + 1);
            SocketSample p0 = i > 0 ? samples.get(i - 1)
                    : (n >= 3 ? naturalStart(p1, p2, samples.get(2)) : reflect(p1, p2));
            SocketSample p3 = i + 2 < n ? samples.get(i + 2)
                    : (n >= 3 ? naturalEnd(samples.get(n - 3), p1, p2) : reflect(p2, p1));
            int limit = i == n - 2 ? subdivisionsPerSegment + 1 : subdivisionsPerSegment;
            for (int s = 0; s < limit; s++) {
                float t = s / (float) subdivisionsPerSegment;
                float u = stepIndex++ / (float) totalSteps;
                out.add(new RibbonSlice(
                        catmullRom(p0.bx(), p1.bx(), p2.bx(), p3.bx(), t),
                        catmullRom(p0.by(), p1.by(), p2.by(), p3.by(), t),
                        catmullRom(p0.bz(), p1.bz(), p2.bz(), p3.bz(), t),
                        catmullRom(p0.tx(), p1.tx(), p2.tx(), p3.tx(), t),
                        catmullRom(p0.ty(), p1.ty(), p2.ty(), p3.ty(), t),
                        catmullRom(p0.tz(), p1.tz(), p2.tz(), p3.tz(), t),
                        u));
            }
        }
        return out;
    }

    /**
     * Misst den größten Knickwinkel in Grad zwischen aufeinanderfolgenden Segmenten der Spitzen-Spur.
     *
     * @param ribbon erzeugter Ribbon-Streifen
     * @return maximaler Winkel in Grad
     */
    public static float maxTipTurnAngleDegrees(List<RibbonSlice> ribbon) {
        if (ribbon.size() < 3) {
            return 0f;
        }
        float maxDeg = 0f;
        for (int i = 1; i < ribbon.size() - 1; i++) {
            RibbonSlice a = ribbon.get(i - 1);
            RibbonSlice b = ribbon.get(i);
            RibbonSlice c = ribbon.get(i + 1);
            float v1x = b.tx() - a.tx();
            float v1y = b.ty() - a.ty();
            float v1z = b.tz() - a.tz();
            float v2x = c.tx() - b.tx();
            float v2y = c.ty() - b.ty();
            float v2z = c.tz() - b.tz();
            double len1 = Math.sqrt(v1x * v1x + v1y * v1y + v1z * v1z);
            double len2 = Math.sqrt(v2x * v2x + v2y * v2y + v2z * v2z);
            if (len1 < 1e-6 || len2 < 1e-6) {
                continue;
            }
            double dot = (v1x * v2x + v1y * v2y + v1z * v2z) / (len1 * len2);
            double clamped = Math.max(-1.0, Math.min(1.0, dot));
            maxDeg = Math.max(maxDeg, (float) Math.toDegrees(Math.acos(clamped)));
        }
        return maxDeg;
    }

    private static SocketSample naturalStart(SocketSample p1, SocketSample p2, SocketSample p3) {
        // Natürlicher Rand (Krümmung 0 bei t = 0): p0 = 2.5*p1 - 2.0*p2 + 0.5*p3
        return new SocketSample(
                2.5f * p1.timeSeconds() - 2f * p2.timeSeconds() + 0.5f * p3.timeSeconds(),
                2.5f * p1.bx() - 2f * p2.bx() + 0.5f * p3.bx(),
                2.5f * p1.by() - 2f * p2.by() + 0.5f * p3.by(),
                2.5f * p1.bz() - 2f * p2.bz() + 0.5f * p3.bz(),
                2.5f * p1.tx() - 2f * p2.tx() + 0.5f * p3.tx(),
                2.5f * p1.ty() - 2f * p2.ty() + 0.5f * p3.ty(),
                2.5f * p1.tz() - 2f * p2.tz() + 0.5f * p3.tz());
    }

    private static SocketSample naturalEnd(SocketSample p0, SocketSample p1, SocketSample p2) {
        // Natürlicher Rand (Krümmung 0 bei t = 1): p3 = 2.5*p2 - 2.0*p1 + 0.5*p0
        return new SocketSample(
                2.5f * p2.timeSeconds() - 2f * p1.timeSeconds() + 0.5f * p0.timeSeconds(),
                2.5f * p2.bx() - 2f * p1.bx() + 0.5f * p0.bx(),
                2.5f * p2.by() - 2f * p1.by() + 0.5f * p0.by(),
                2.5f * p2.bz() - 2f * p1.bz() + 0.5f * p0.bz(),
                2.5f * p2.tx() - 2f * p1.tx() + 0.5f * p0.tx(),
                2.5f * p2.ty() - 2f * p1.ty() + 0.5f * p0.ty(),
                2.5f * p2.tz() - 2f * p1.tz() + 0.5f * p0.tz());
    }

    private static SocketSample reflect(SocketSample pivot, SocketSample neighbor) {
        return new SocketSample(
                2f * pivot.timeSeconds() - neighbor.timeSeconds(),
                2f * pivot.bx() - neighbor.bx(),
                2f * pivot.by() - neighbor.by(),
                2f * pivot.bz() - neighbor.bz(),
                2f * pivot.tx() - neighbor.tx(),
                2f * pivot.ty() - neighbor.ty(),
                2f * pivot.tz() - neighbor.tz());
    }

    private static float catmullRom(float p0, float p1, float p2, float p3, float t) {
        float t2 = t * t;
        float t3 = t2 * t;
        return 0.5f * ((2f * p1)
                + (-p0 + p2) * t
                + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2
                + (-p0 + 3f * p1 - 3f * p2 + p3) * t3);
    }
}
