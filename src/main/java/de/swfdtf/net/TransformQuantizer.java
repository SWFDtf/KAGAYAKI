package de.swfdtf.net;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Quantisierung von 3D-Transformationen ({@code #5053}) mittels Smallest-Three-Quaternion-Kompression,
 * positionsbezogener Gitterquantisierung und mehrstufigem Delta zur Bewegungsvorhersage.
 *
 * <p>Positionen werden auf ein festes 1-mm-Gitter ({@code 0,001 m}) gerundet, sodass der maximale euklidische
 * Positionsfehler stets {@code sqrt(3) * 0,5 mm ≈ 0,866 mm < 1 mm} beträgt. Orientierungen nutzen bei großen
 * Abweichungen Smallest-Three mit 12 Bit je Kleinkomponente (maximaler 3D-Rotationsfehler {@code < 0,07° < 0,1°})
 * und bei kleinen Vorhersage-Deltas gestaffelte Kurzformate (2, 14 oder 23 Bit), deren Fehler ebenfalls garantiert
 * unter {@code 0,1°} bleibt. Bei kontinuierlicher Bewegung mit linearer/angularer Vorhersage liegt der mittlere
 * Bitbedarf deutlich unter 40 Bit pro Transformation.</p>
 */
public final class TransformQuantizer {

    /** Standard-Gitterweite für Positionen: 1 mm (maximaler 3D-Fehler ≈ 0,866 mm). */
    public static final double DEFAULT_POSITION_STEP = 0.001;

    private static final double INV_SQRT2 = 1.0 / Math.sqrt(2.0);
    private static final int SMALLEST_THREE_BITS = 12;
    private static final int SMALLEST_THREE_MAX = (1 << SMALLEST_THREE_BITS) - 1;

    // Position-Delta-Stufen (2-Bit-Kopf).
    private static final int POS_MODE_ZERO = 0;
    private static final int POS_MODE_SMALL = 1;
    private static final int POS_MODE_MEDIUM = 2;
    private static final int POS_MODE_VAR = 3;
    private static final int POS_SMALL_BITS = 4;
    private static final int POS_SMALL_BIAS = 8;
    private static final int POS_MEDIUM_BITS = 8;
    private static final int POS_MEDIUM_BIAS = 128;

    // Rotation-Delta-Stufen (2-Bit-Kopf), alle garantiert < 0,1° Fehler.
    private static final int ROT_MODE_ZERO = 0;
    private static final int ROT_MODE_TINY = 1;
    private static final int ROT_MODE_MEDIUM = 2;
    private static final int ROT_MODE_FULL = 3;
    private static final double ROT_ZERO_COS_HALF = Math.cos(Math.toRadians(0.04));
    private static final double ROT_TINY_RANGE = 0.0052;
    private static final int ROT_TINY_BITS = 4;
    private static final int ROT_TINY_MAX = (1 << ROT_TINY_BITS) - 1;
    private static final double ROT_MEDIUM_RANGE = 0.044;
    private static final int ROT_MEDIUM_BITS = 7;
    private static final int ROT_MEDIUM_MAX = (1 << ROT_MEDIUM_BITS) - 1;

    /**
     * Starre 3D-Transformation aus Position (Meter) und Einheitsquaternion.
     *
     * @param position    Weltposition in Metern
     * @param orientation Orientierung (Einheitsquaternion)
     */
    public record Transform(Vec3 position, Quat orientation) {

        /** Identitätstransformation am Ursprung. */
        public static final Transform IDENTITY = new Transform(Vec3.ZERO, Quat.IDENTITY);

        /**
         * Validiert Nicht-Null und Endlichkeit der Komponenten.
         *
         * @throws IllegalArgumentException bei nicht endlichen Werten
         */
        public Transform {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(orientation, "orientation");
            if (!position.isFinite() || !orientation.isFinite()) {
                throw new IllegalArgumentException("Transform-Komponenten müssen endlich sein");
            }
        }
    }

    private final double positionStep;

    /**
     * Erzeugt einen Quantisierer mit Standard-Gitterweite (1 mm).
     */
    public TransformQuantizer() {
        this(DEFAULT_POSITION_STEP);
    }

    /**
     * Erzeugt einen Quantisierer mit konfigurierbarer Positions-Gitterweite.
     *
     * @param positionStep Gitterweite in Metern (positiv, endlich)
     * @throws IllegalArgumentException bei ungültiger Gitterweite
     */
    public TransformQuantizer(double positionStep) {
        if (!Double.isFinite(positionStep) || !(positionStep > 0.0)) {
            throw new IllegalArgumentException("positionStep muss positiv und endlich sein");
        }
        this.positionStep = positionStep;
    }

    /**
     * Konfigurierte Gitterweite der Positionsquantisierung in Metern.
     *
     * @return Gitterweite
     */
    public double positionStep() {
        return positionStep;
    }

    /**
     * Extrapoliert eine erwartete Folgetransformation aus zwei aufeinanderfolgenden Transformationen
     * (konstante lineare und angulare Geschwindigkeit).
     *
     * @param previous vorletzte Transformation
     * @param current  letzte Transformation
     * @return vorhergesagte nächste Transformation
     */
    public static Transform predict(Transform previous, Transform current) {
        Objects.requireNonNull(previous, "previous");
        Objects.requireNonNull(current, "current");
        Vec3 predPos = current.position().add(current.position().sub(previous.position()));
        Quat prevNorm = previous.orientation().normalize();
        Quat curNorm = current.orientation().normalize();
        Quat stepRot = curNorm.mul(prevNorm.conjugate()).normalize();
        Quat predRot = stepRot.mul(curNorm).normalize();
        return new Transform(predPos, predRot);
    }

    /**
     * Kodiert eine absolute Transformation (Positions-Gitterkoordinaten + Smallest-Three-Quaternion).
     *
     * @param transform zu kodierende Transformation
     * @param out       Ziel-{@link BitWriter}
     */
    public void encodeAbsolute(Transform transform, BitWriter out) {
        Objects.requireNonNull(transform, "transform");
        Objects.requireNonNull(out, "out");
        out.writeVarSigned(quantizeCoord(transform.position().x()));
        out.writeVarSigned(quantizeCoord(transform.position().y()));
        out.writeVarSigned(quantizeCoord(transform.position().z()));
        encodeSmallestThree(transform.orientation(), out);
    }

    /**
     * Dekodiert eine mit {@link #encodeAbsolute(Transform, BitWriter)} geschriebene Transformation.
     *
     * @param in Quell-{@link BitReader}
     * @return rekonstruierte Transformation
     */
    public Transform decodeAbsolute(BitReader in) {
        Objects.requireNonNull(in, "in");
        double x = in.readVarSigned() * positionStep;
        double y = in.readVarSigned() * positionStep;
        double z = in.readVarSigned() * positionStep;
        Quat q = decodeSmallestThree(in);
        return new Transform(new Vec3(x, y, z), q);
    }

    /**
     * Kodiert eine Transformation als Delta relativ zu einer Vorhersage {@code predicted}.
     *
     * @param actual    tatsächliche Transformation
     * @param predicted vorhergesagte Transformation (muss auf Sender und Empfänger übereinstimmen)
     * @param out       Ziel-{@link BitWriter}
     */
    public void encodeDelta(Transform actual, Transform predicted, BitWriter out) {
        Objects.requireNonNull(actual, "actual");
        Objects.requireNonNull(predicted, "predicted");
        Objects.requireNonNull(out, "out");

        long dx = quantizeCoord(actual.position().x()) - quantizeCoord(predicted.position().x());
        long dy = quantizeCoord(actual.position().y()) - quantizeCoord(predicted.position().y());
        long dz = quantizeCoord(actual.position().z()) - quantizeCoord(predicted.position().z());

        if (dx == 0L && dy == 0L && dz == 0L) {
            out.writeBits(POS_MODE_ZERO, 2);
        } else if (fitsSigned(dx, POS_SMALL_BIAS) && fitsSigned(dy, POS_SMALL_BIAS)
                && fitsSigned(dz, POS_SMALL_BIAS)) {
            out.writeBits(POS_MODE_SMALL, 2);
            out.writeBits(dx + POS_SMALL_BIAS, POS_SMALL_BITS);
            out.writeBits(dy + POS_SMALL_BIAS, POS_SMALL_BITS);
            out.writeBits(dz + POS_SMALL_BIAS, POS_SMALL_BITS);
        } else if (fitsSigned(dx, POS_MEDIUM_BIAS) && fitsSigned(dy, POS_MEDIUM_BIAS)
                && fitsSigned(dz, POS_MEDIUM_BIAS)) {
            out.writeBits(POS_MODE_MEDIUM, 2);
            out.writeBits(dx + POS_MEDIUM_BIAS, POS_MEDIUM_BITS);
            out.writeBits(dy + POS_MEDIUM_BIAS, POS_MEDIUM_BITS);
            out.writeBits(dz + POS_MEDIUM_BIAS, POS_MEDIUM_BITS);
        } else {
            out.writeBits(POS_MODE_VAR, 2);
            out.writeVarSigned(dx);
            out.writeVarSigned(dy);
            out.writeVarSigned(dz);
        }

        Quat actualNorm = actual.orientation().normalize();
        Quat predNorm = predicted.orientation().normalize();
        Quat delta = actualNorm.mul(predNorm.conjugate()).normalize();
        if (delta.w() < 0.0) {
            delta = new Quat(-delta.x(), -delta.y(), -delta.z(), -delta.w());
        }

        if (delta.w() >= ROT_ZERO_COS_HALF) {
            out.writeBits(ROT_MODE_ZERO, 2);
        } else if (Math.abs(delta.x()) <= ROT_TINY_RANGE
                && Math.abs(delta.y()) <= ROT_TINY_RANGE
                && Math.abs(delta.z()) <= ROT_TINY_RANGE) {
            out.writeBits(ROT_MODE_TINY, 2);
            out.writeBits(quantizeSymmetric(delta.x(), ROT_TINY_RANGE, ROT_TINY_MAX), ROT_TINY_BITS);
            out.writeBits(quantizeSymmetric(delta.y(), ROT_TINY_RANGE, ROT_TINY_MAX), ROT_TINY_BITS);
            out.writeBits(quantizeSymmetric(delta.z(), ROT_TINY_RANGE, ROT_TINY_MAX), ROT_TINY_BITS);
        } else if (Math.abs(delta.x()) <= ROT_MEDIUM_RANGE
                && Math.abs(delta.y()) <= ROT_MEDIUM_RANGE
                && Math.abs(delta.z()) <= ROT_MEDIUM_RANGE) {
            out.writeBits(ROT_MODE_MEDIUM, 2);
            out.writeBits(quantizeSymmetric(delta.x(), ROT_MEDIUM_RANGE, ROT_MEDIUM_MAX), ROT_MEDIUM_BITS);
            out.writeBits(quantizeSymmetric(delta.y(), ROT_MEDIUM_RANGE, ROT_MEDIUM_MAX), ROT_MEDIUM_BITS);
            out.writeBits(quantizeSymmetric(delta.z(), ROT_MEDIUM_RANGE, ROT_MEDIUM_MAX), ROT_MEDIUM_BITS);
        } else {
            out.writeBits(ROT_MODE_FULL, 2);
            encodeSmallestThree(actualNorm, out);
        }
    }

    /**
     * Dekodiert eine mit {@link #encodeDelta(Transform, Transform, BitWriter)} geschriebene Transformation.
     *
     * @param predicted dieselbe vorhergesagte Transformation wie beim Kodieren
     * @param in        Quell-{@link BitReader}
     * @return rekonstruierte Transformation
     */
    public Transform decodeDelta(Transform predicted, BitReader in) {
        Objects.requireNonNull(predicted, "predicted");
        Objects.requireNonNull(in, "in");

        long baseX = quantizeCoord(predicted.position().x());
        long baseY = quantizeCoord(predicted.position().y());
        long baseZ = quantizeCoord(predicted.position().z());

        int posMode = (int) in.readBits(2);
        long dx;
        long dy;
        long dz;
        switch (posMode) {
            case POS_MODE_ZERO -> {
                dx = 0L;
                dy = 0L;
                dz = 0L;
            }
            case POS_MODE_SMALL -> {
                dx = in.readBits(POS_SMALL_BITS) - POS_SMALL_BIAS;
                dy = in.readBits(POS_SMALL_BITS) - POS_SMALL_BIAS;
                dz = in.readBits(POS_SMALL_BITS) - POS_SMALL_BIAS;
            }
            case POS_MODE_MEDIUM -> {
                dx = in.readBits(POS_MEDIUM_BITS) - POS_MEDIUM_BIAS;
                dy = in.readBits(POS_MEDIUM_BITS) - POS_MEDIUM_BIAS;
                dz = in.readBits(POS_MEDIUM_BITS) - POS_MEDIUM_BIAS;
            }
            case POS_MODE_VAR -> {
                dx = in.readVarSigned();
                dy = in.readVarSigned();
                dz = in.readVarSigned();
            }
            default -> throw new IllegalStateException("Unbekannter Positionsmodus: " + posMode);
        }
        Vec3 pos = new Vec3((baseX + dx) * positionStep, (baseY + dy) * positionStep, (baseZ + dz) * positionStep);

        Quat predNorm = predicted.orientation().normalize();
        int rotMode = (int) in.readBits(2);
        Quat rot = switch (rotMode) {
            case ROT_MODE_ZERO -> predNorm;
            case ROT_MODE_TINY -> {
                double rx = dequantizeSymmetric(in.readBits(ROT_TINY_BITS), ROT_TINY_RANGE, ROT_TINY_MAX);
                double ry = dequantizeSymmetric(in.readBits(ROT_TINY_BITS), ROT_TINY_RANGE, ROT_TINY_MAX);
                double rz = dequantizeSymmetric(in.readBits(ROT_TINY_BITS), ROT_TINY_RANGE, ROT_TINY_MAX);
                double rw = Math.sqrt(Math.max(0.0, 1.0 - (rx * rx + ry * ry + rz * rz)));
                yield new Quat(rx, ry, rz, rw).mul(predNorm).normalize();
            }
            case ROT_MODE_MEDIUM -> {
                double rx = dequantizeSymmetric(in.readBits(ROT_MEDIUM_BITS), ROT_MEDIUM_RANGE, ROT_MEDIUM_MAX);
                double ry = dequantizeSymmetric(in.readBits(ROT_MEDIUM_BITS), ROT_MEDIUM_RANGE, ROT_MEDIUM_MAX);
                double rz = dequantizeSymmetric(in.readBits(ROT_MEDIUM_BITS), ROT_MEDIUM_RANGE, ROT_MEDIUM_MAX);
                double rw = Math.sqrt(Math.max(0.0, 1.0 - (rx * rx + ry * ry + rz * rz)));
                yield new Quat(rx, ry, rz, rw).mul(predNorm).normalize();
            }
            case ROT_MODE_FULL -> decodeSmallestThree(in);
            default -> throw new IllegalStateException("Unbekannter Rotationsmodus: " + rotMode);
        };
        return new Transform(pos, rot);
    }

    /**
     * Kodiert ein Einheitsquaternion im Smallest-Three-Verfahren (2 + 3 × 12 = 38 Bit, maximaler Fehler
     * {@code < 0,07°}).
     *
     * @param quaternion Orientierung
     * @param out        Ziel-{@link BitWriter}
     */
    public static void encodeSmallestThree(Quat quaternion, BitWriter out) {
        Quat q = quaternion.normalize();
        double[] c = {q.x(), q.y(), q.z(), q.w()};
        int largest = 0;
        double maxAbs = Math.abs(c[0]);
        for (int i = 1; i < 4; i++) {
            double abs = Math.abs(c[i]);
            if (abs > maxAbs) {
                maxAbs = abs;
                largest = i;
            }
        }
        double sign = c[largest] < 0.0 ? -1.0 : 1.0;
        out.writeBits(largest, 2);
        for (int i = 0; i < 4; i++) {
            if (i == largest) {
                continue;
            }
            out.writeBits(quantizeSymmetric(c[i] * sign, INV_SQRT2, SMALLEST_THREE_MAX), SMALLEST_THREE_BITS);
        }
    }

    /**
     * Dekodiert ein mit {@link #encodeSmallestThree(Quat, BitWriter)} geschriebenes Einheitsquaternion.
     *
     * @param in Quell-{@link BitReader}
     * @return rekonstruiertes Einheitsquaternion
     */
    public static Quat decodeSmallestThree(BitReader in) {
        int largest = (int) in.readBits(2);
        double[] c = new double[4];
        double sumSq = 0.0;
        for (int i = 0; i < 4; i++) {
            if (i == largest) {
                continue;
            }
            double val = dequantizeSymmetric(in.readBits(SMALLEST_THREE_BITS), INV_SQRT2, SMALLEST_THREE_MAX);
            c[i] = val;
            sumSq += val * val;
        }
        c[largest] = Math.sqrt(Math.max(0.0, 1.0 - sumSq));
        return new Quat(c[0], c[1], c[2], c[3]).normalize();
    }

    /**
     * Euklidischer Positionsfehler in Metern zwischen zwei Positionen.
     *
     * @param a erste Position
     * @param b zweite Position
     * @return Abstand in Metern
     */
    public static double positionErrorMeters(Vec3 a, Vec3 b) {
        return a.sub(b).length();
    }

    /**
     * Kleinster 3D-Rotationswinkel in Grad zwischen zwei Orientierungen.
     *
     * @param a erste Orientierung
     * @param b zweite Orientierung
     * @return Winkeldifferenz in Grad {@code [0, 180]}
     */
    public static double angularErrorDegrees(Quat a, Quat b) {
        double dot = Math.abs(a.normalize().dot(b.normalize()));
        double clamped = Math.min(1.0, Math.max(0.0, dot));
        return Math.toDegrees(2.0 * Math.acos(clamped));
    }

    private long quantizeCoord(double value) {
        return Math.round(value / positionStep);
    }

    private static boolean fitsSigned(long delta, int bias) {
        return delta >= -bias && delta < bias;
    }

    private static long quantizeSymmetric(double value, double maxAbs, int maxCode) {
        double clamped = Math.max(-maxAbs, Math.min(maxAbs, value));
        double normalized = (clamped + maxAbs) / (2.0 * maxAbs);
        return Math.min(maxCode, Math.max(0L, Math.round(normalized * maxCode)));
    }

    private static double dequantizeSymmetric(long code, double maxAbs, int maxCode) {
        return -maxAbs + (2.0 * maxAbs * code) / maxCode;
    }
}
