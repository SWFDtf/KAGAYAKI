package de.swfdtf.state;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.nio.ByteBuffer;

/**
 * Writes JOML values of a minigame into a state buffer and reads them back into existing objects, bit exact and
 * without allocations ({@code #2331}).
 */
public final class MinigamePhysicsSnapshotAdapter {

    private MinigamePhysicsSnapshotAdapter() {
    }

    /**
     * Writes a vector, 8 bytes.
     *
     * @param out buffer
     * @param v   value
     */
    public static void write(ByteBuffer out, Vector2f v) {
        out.putFloat(v.x).putFloat(v.y);
    }

    /**
     * Writes a vector, 12 bytes.
     *
     * @param out buffer
     * @param v   value
     */
    public static void write(ByteBuffer out, Vector3f v) {
        out.putFloat(v.x).putFloat(v.y).putFloat(v.z);
    }

    /**
     * Writes a rotation, 16 bytes.
     *
     * @param out buffer
     * @param q   value
     */
    public static void write(ByteBuffer out, Quaternionf q) {
        out.putFloat(q.x).putFloat(q.y).putFloat(q.z).putFloat(q.w);
    }

    /**
     * Writes a matrix, 64 bytes in column major order.
     *
     * @param out buffer
     * @param m   value
     */
    public static void write(ByteBuffer out, Matrix4f m) {
        m.get(out.position(), out);
        out.position(out.position() + 64);
    }

    /**
     * Reads a vector.
     *
     * @param in     buffer
     * @param target receives the value
     */
    public static void read(ByteBuffer in, Vector2f target) {
        target.x = in.getFloat();
        target.y = in.getFloat();
    }

    /**
     * Reads a vector.
     *
     * @param in     buffer
     * @param target receives the value
     */
    public static void read(ByteBuffer in, Vector3f target) {
        target.x = in.getFloat();
        target.y = in.getFloat();
        target.z = in.getFloat();
    }

    /**
     * Reads a rotation.
     *
     * @param in     buffer
     * @param target receives the value
     */
    public static void read(ByteBuffer in, Quaternionf target) {
        target.x = in.getFloat();
        target.y = in.getFloat();
        target.z = in.getFloat();
        target.w = in.getFloat();
    }

    /**
     * Reads a matrix.
     *
     * @param in     buffer
     * @param target receives the value
     */
    public static void read(ByteBuffer in, Matrix4f target) {
        target.set(in.position(), in);
        in.position(in.position() + 64);
    }
}
