package de.swfdtf.core;

import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Mat3;
import de.swfdtf.math.NativeMatrixBuffer;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.SoaMatrix4Batch;
import de.swfdtf.math.Transform2D;
import de.swfdtf.math.Vec2f;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.Aabb;
import net.jqwik.api.ForAll;
import net.jqwik.api.GenerationMode;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.DoubleRange;
import net.jqwik.api.constraints.FloatRange;
import net.jqwik.api.lifecycle.AfterProperty;
import net.jqwik.api.lifecycle.BeforeProperty;
import org.joml.Intersectionf;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echte jqwik-Property-Tests für die JOML-Wrapper- und Engine-Mathematik ({@code #3229}).
 *
 * <p>Jede Property läuft mit {@value #TRIES} zufälligen jqwik-Stichproben ({@link GenerationMode#RANDOMIZED});
 * {@link #verifySampleCount()} prüft nach jeder Property, dass tatsächlich {@value #TRIES} Stichproben geprüft
 * wurden. Alle Invarianten halten innerhalb der Toleranz {@code 1e-5}.</p>
 */
class MathTransformJqwikPropertyTest {

    private static final int TRIES = 10_000;
    private static final float TOLERANCE = 1e-5f;
    private static final double DOUBLE_TOLERANCE = 1e-5;

    private final AtomicInteger checks = new AtomicInteger();

    @BeforeProperty
    void resetSampleCount() {
        checks.set(0);
    }

    @AfterProperty
    void verifySampleCount() {
        assertEquals(TRIES, checks.get(), "jqwik must check exactly " + TRIES + " samples");
    }

    /**
     * Invertierbarkeit: {@code M·M⁻¹ = M⁻¹·M = I} für JOML-{@link Matrix4f}, {@link SoaMatrix4Batch} und die
     * Rücktransformation eines Punkts; {@link NativeMatrixBuffer} schreibt Column-Major exakt.
     */
    @Property(tries = TRIES, generation = GenerationMode.RANDOMIZED)
    void matrixInvertibility(
            @ForAll @FloatRange(min = -5f, max = 5f) float tx,
            @ForAll @FloatRange(min = -5f, max = 5f) float ty,
            @ForAll @FloatRange(min = -5f, max = 5f) float tz,
            @ForAll @FloatRange(min = -1f, max = 1f) float qx,
            @ForAll @FloatRange(min = -1f, max = 1f) float qy,
            @ForAll @FloatRange(min = -1f, max = 1f) float qz,
            @ForAll @FloatRange(min = 0.2f, max = 1f) float qw,
            @ForAll @FloatRange(min = 0.5f, max = 2f) float sx,
            @ForAll @FloatRange(min = -2f, max = -0.5f) float sy,
            @ForAll @FloatRange(min = 0.5f, max = 2f) float sz) {
        checks.incrementAndGet();
        Matrix4f mat = new Matrix4f()
                .translate(tx, ty, tz)
                .rotate(new Quaternionf(qx, qy, qz, qw).normalize())
                .scale(sx, sy, sz);
        Matrix4f inv = mat.invert(new Matrix4f());
        Matrix4f identity = new Matrix4f();
        assertMatrixNear(identity, mat.mul(inv, new Matrix4f()));
        assertMatrixNear(identity, inv.mul(mat, new Matrix4f()));

        SoaMatrix4Batch left = new SoaMatrix4Batch(1);
        SoaMatrix4Batch right = new SoaMatrix4Batch(1);
        SoaMatrix4Batch product = new SoaMatrix4Batch(1);
        left.set(0, mat);
        right.set(0, inv);
        SoaMatrix4Batch.mul(left, right, product, 0, 1);
        assertMatrixNear(identity, product.get(0, new Matrix4f()));

        ByteBuffer nativeBuf = MemoryUtil.memAlloc(NativeMatrixBuffer.MATRIX_BYTES);
        try {
            NativeMatrixBuffer buffer = NativeMatrixBuffer.wrap(nativeBuf);
            buffer.reset().putMatrix(mat);
            for (int col = 0; col < 4; col++) {
                for (int row = 0; row < 4; row++) {
                    assertEquals(mat.get(col, row), buffer.getFloat((long) (col * 4 + row) * Float.BYTES));
                }
            }
        } finally {
            MemoryUtil.memFree(nativeBuf);
        }

        Vector4f v = new Vector4f(sx, ty * 0.1f, tz * 0.1f, 1.0f);
        Vector4f restored = inv.transform(mat.transform(v, new Vector4f()), new Vector4f());
        assertEquals(v.x, restored.x, TOLERANCE);
        assertEquals(v.y, restored.y, TOLERANCE);
        assertEquals(v.z, restored.z, TOLERANCE);

        Mat3 m3 = Quat.fromAxisAngle(new Vec3(qx, qy, qz + 1.5), qx * Math.PI).toMat3()
                .mul(Mat3.diagonal(sx, sy, sz));
        assertMat3Near(Mat3.IDENTITY, m3.mul(m3.inverse()));
    }

    /**
     * Orthogonalität: Rotationsmatrizen aus normierten Quaternionen erfüllen {@code R·Rᵀ = I}, {@code det R = 1}
     * und erhalten Vektorlängen (JOML und Engine-{@link Quat}/{@link Mat3}).
     */
    @Property(tries = TRIES, generation = GenerationMode.RANDOMIZED)
    void rotationOrthogonality(
            @ForAll @FloatRange(min = -2f, max = 2f) float qx,
            @ForAll @FloatRange(min = -2f, max = 2f) float qy,
            @ForAll @FloatRange(min = -2f, max = 2f) float qz,
            @ForAll @FloatRange(min = 0.25f, max = 1f) float qw,
            @ForAll @FloatRange(min = -10f, max = 10f) float vx,
            @ForAll @FloatRange(min = -10f, max = 10f) float vy,
            @ForAll @FloatRange(min = -10f, max = 10f) float vz) {
        checks.incrementAndGet();
        Matrix4f rot = new Matrix4f().rotation(new Quaternionf(qx, qy, qz, qw).normalize());
        assertMatrixNear(new Matrix4f(), rot.mul(rot.transpose(new Matrix4f()), new Matrix4f()));
        assertEquals(1.0f, rot.determinant(), TOLERANCE);
        Vector3f vec = new Vector3f(vx, vy, vz);
        float length = vec.length();
        Vector3f rotated = rot.transformDirection(vec, new Vector3f());
        assertEquals(length, rotated.length(), TOLERANCE * Math.max(1.0f, length));

        Mat3 engine = new Quat(qx, qy, qz, qw).normalize().toMat3();
        assertMat3Near(Mat3.IDENTITY, engine.mul(engine.transpose()));
        assertEquals(1.0, engine.determinant(), DOUBLE_TOLERANCE);
    }

    /**
     * Quaternion-Normierung: Normierung, Produkt, Slerp und Nlerp bleiben auf der Einheitskugel; {@code q} und
     * {@code -q} rotieren identisch; Engine-{@link Quat} ({@code exp}, {@code mul}, {@code integrate},
     * {@code nlerp}) bleibt normiert und {@code q⁻¹(q(v)) = v}.
     */
    @Property(tries = TRIES, generation = GenerationMode.RANDOMIZED)
    void quaternionNormalization(
            @ForAll @FloatRange(min = -2f, max = 2f) float ax,
            @ForAll @FloatRange(min = -2f, max = 2f) float ay,
            @ForAll @FloatRange(min = -2f, max = 2f) float az,
            @ForAll @FloatRange(min = 0.25f, max = 1f) float aw,
            @ForAll @FloatRange(min = -2f, max = 2f) float bx,
            @ForAll @FloatRange(min = -2f, max = 2f) float by,
            @ForAll @FloatRange(min = -2f, max = 2f) float bz,
            @ForAll @FloatRange(min = -1f, max = -0.25f) float bw,
            @ForAll @FloatRange(min = 0f, max = 1f) float t) {
        checks.incrementAndGet();
        Quaternionf qa = new Quaternionf(ax, ay, az, aw).normalize();
        Quaternionf qb = new Quaternionf(bx, by, bz, bw).normalize();
        assertEquals(1.0f, qa.lengthSquared(), TOLERANCE);
        assertEquals(1.0f, qb.lengthSquared(), TOLERANCE);
        assertEquals(1.0f, qa.mul(qb, new Quaternionf()).lengthSquared(), TOLERANCE);
        assertEquals(1.0f, qa.slerp(qb, t, new Quaternionf()).lengthSquared(), TOLERANCE);
        assertEquals(1.0f, qa.nlerp(qb, t, new Quaternionf()).lengthSquared(), TOLERANCE);
        Vector3f v = new Vector3f(bx, by, bz);
        Vector3f viaQ = qa.transform(v, new Vector3f());
        Vector3f viaNegQ = new Quaternionf(-qa.x, -qa.y, -qa.z, -qa.w).transform(v, new Vector3f());
        assertTrue(viaQ.distance(viaNegQ) <= TOLERANCE);

        Quat eqa = new Quat(ax, ay, az, aw).normalize();
        Quat eqb = Quat.exp(new Vec3(bx, by, bz));
        Vec3 omega = new Vec3(bx, by, bz);
        assertEquals(1.0, eqa.lengthSquared(), DOUBLE_TOLERANCE);
        assertEquals(1.0, eqb.lengthSquared(), DOUBLE_TOLERANCE);
        assertEquals(1.0, eqa.mul(eqb).lengthSquared(), DOUBLE_TOLERANCE);
        assertEquals(1.0, eqa.integrate(omega, 1.0 / 60.0).lengthSquared(), DOUBLE_TOLERANCE);
        assertEquals(1.0, eqa.nlerp(eqb, t).lengthSquared(), DOUBLE_TOLERANCE);
        assertTrue(eqa.inverseRotate(eqa.rotate(omega)).sub(omega).length() <= DOUBLE_TOLERANCE);
    }

    /**
     * AABB-Schnitt-Symmetrie: {@code a∩b ⇔ b∩a} für {@link Rect2f}, {@link Aabb} und JOML
     * {@link Intersectionf#testAabAab}; Engine und JOML stimmen überein, die Vereinigung enthält beide Boxen.
     */
    @Property(tries = TRIES, generation = GenerationMode.RANDOMIZED)
    void aabbIntersectionSymmetry(
            @ForAll @FloatRange(min = -50f, max = 50f) float ax,
            @ForAll @FloatRange(min = -50f, max = 50f) float ay,
            @ForAll @FloatRange(min = -50f, max = 50f) float az,
            @ForAll @FloatRange(min = 0f, max = 25f) float ahx,
            @ForAll @FloatRange(min = 0f, max = 25f) float ahy,
            @ForAll @FloatRange(min = 0f, max = 25f) float ahz,
            @ForAll @FloatRange(min = -50f, max = 50f) float bx,
            @ForAll @FloatRange(min = -50f, max = 50f) float by,
            @ForAll @FloatRange(min = -50f, max = 50f) float bz,
            @ForAll @FloatRange(min = 0f, max = 25f) float bh,
            @ForAll @DoubleRange(min = -250, max = 250) double offset) {
        checks.incrementAndGet();
        Rect2f ra = new Rect2f(ax, ay, ahx * 2, ahy * 2);
        Rect2f rb = new Rect2f(bx, by, bh * 2, bh);
        assertEquals(ra.intersects(rb), rb.intersects(ra));
        Rect2f rat = ra.translate((float) offset, (float) -offset);
        Rect2f rbt = rb.translate((float) offset, (float) -offset);
        assertEquals(rat.intersects(rbt), rbt.intersects(rat));

        Aabb a = Aabb.ofCenter(new Vec3(ax, ay, az), new Vec3(ahx, ahy, ahz));
        Aabb b = Aabb.ofCenter(new Vec3(bx, by, bz), new Vec3(bh, bh * 0.5, bh * 2));
        assertEquals(a.overlaps(b), b.overlaps(a));
        assertTrue(a.overlaps(a) && b.overlaps(b));
        boolean jomlAb = Intersectionf.testAabAab(
                (float) a.minX(), (float) a.minY(), (float) a.minZ(),
                (float) a.maxX(), (float) a.maxY(), (float) a.maxZ(),
                (float) b.minX(), (float) b.minY(), (float) b.minZ(),
                (float) b.maxX(), (float) b.maxY(), (float) b.maxZ());
        boolean jomlBa = Intersectionf.testAabAab(
                (float) b.minX(), (float) b.minY(), (float) b.minZ(),
                (float) b.maxX(), (float) b.maxY(), (float) b.maxZ(),
                (float) a.minX(), (float) a.minY(), (float) a.minZ(),
                (float) a.maxX(), (float) a.maxY(), (float) a.maxZ());
        assertEquals(jomlAb, jomlBa);
        Aabb union = a.union(b);
        assertTrue(union.contains(a) && union.contains(b));
    }

    /**
     * Vektor- und Transform-Invarianten: Kommutativität und Dreiecksungleichung ({@link Vec2f}), Skalarprodukt-
     * Symmetrie und Kreuzprodukt-Orthogonalität (JOML {@link Vector3f}), {@link Transform2D#lerpTo} an den Enden.
     */
    @Property(tries = TRIES, generation = GenerationMode.RANDOMIZED)
    void vectorAndTransformInvariants(
            @ForAll @FloatRange(min = -100f, max = 100f) float ax,
            @ForAll @FloatRange(min = -100f, max = 100f) float ay,
            @ForAll @FloatRange(min = -100f, max = 100f) float az,
            @ForAll @FloatRange(min = -100f, max = 100f) float bx,
            @ForAll @FloatRange(min = -100f, max = 100f) float by,
            @ForAll @FloatRange(min = -100f, max = 100f) float bz) {
        checks.incrementAndGet();
        Vec2f a2 = new Vec2f(ax, ay);
        Vec2f b2 = new Vec2f(bx, by);
        assertEquals(a2.add(b2).x(), b2.add(a2).x(), TOLERANCE);
        assertEquals(a2.add(b2).y(), b2.add(a2).y(), TOLERANCE);
        assertTrue(a2.add(b2).length() <= a2.length() + b2.length() + TOLERANCE * 100.0f);

        Vector3f ja = new Vector3f(ax, ay, az);
        Vector3f jb = new Vector3f(bx, by, bz);
        assertEquals(ja.dot(jb), jb.dot(ja), TOLERANCE);
        Vector3f cross = ja.cross(jb, new Vector3f());
        // Relative Toleranz 1e-5 bezogen auf |a|·|b|·|a×b| (float-Auslöschung im Skalarprodukt).
        float scale = Math.max(1.0f, cross.length() * (ja.length() + jb.length()));
        assertTrue(Math.abs(cross.dot(ja)) <= TOLERANCE * scale);
        assertTrue(Math.abs(cross.dot(jb)) <= TOLERANCE * scale);

        Transform2D t0 = new Transform2D().setXpos(ax).setYpos(ay).setZoom(1.0f).setAlpha(0.25f)
                .setColorMatrix(ColorMatrix4f.brightness(0.1f));
        Transform2D t1 = new Transform2D().setXpos(bx).setYpos(by).setZoom(2.0f).setAlpha(0.9f)
                .setColorMatrix(ColorMatrix4f.contrast(1.2f));
        assertEquals(t0.getXpos(), t0.copy().lerpTo(t1, 0.0f).getXpos(), TOLERANCE);
        assertEquals(t1.getXpos(), t0.copy().lerpTo(t1, 1.0f).getXpos(), TOLERANCE);
        assertEquals(t1.getAlpha(), t0.copy().lerpTo(t1, 1.0f).getAlpha(), TOLERANCE);
    }

    private static void assertMatrixNear(Matrix4f expected, Matrix4f actual) {
        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                assertEquals(expected.get(col, row), actual.get(col, row), TOLERANCE);
            }
        }
    }

    private static void assertMat3Near(Mat3 expected, Mat3 actual) {
        double[] e = {expected.m00(), expected.m01(), expected.m02(), expected.m10(), expected.m11(),
            expected.m12(), expected.m20(), expected.m21(), expected.m22()};
        double[] a = {actual.m00(), actual.m01(), actual.m02(), actual.m10(), actual.m11(), actual.m12(),
            actual.m20(), actual.m21(), actual.m22()};
        for (int i = 0; i < e.length; i++) {
            assertEquals(e[i], a[i], DOUBLE_TOLERANCE);
        }
    }
}
