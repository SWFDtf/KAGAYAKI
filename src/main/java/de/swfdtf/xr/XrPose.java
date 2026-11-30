package de.swfdtf.xr;

/**
 * Pose nach OpenXR {@code XrPosef}: Position in Metern und Orientierung als Einheitsquaternion ({@code #6024}).
 *
 * @param px Position x
 * @param py Position y
 * @param pz Position z
 * @param qx Quaternion x
 * @param qy Quaternion y
 * @param qz Quaternion z
 * @param qw Quaternion w
 */
public record XrPose(float px, float py, float pz, float qx, float qy, float qz, float qw) {

    /** Ursprung ohne Rotation. */
    public static final XrPose IDENTITY = new XrPose(0, 0, 0, 0, 0, 0, 1);

    /**
     * Pose ohne Rotation an einer Position.
     *
     * @param x Position x
     * @param y Position y
     * @param z Position z
     * @return Pose
     */
    public static XrPose at(float x, float y, float z) {
        return new XrPose(x, y, z, 0, 0, 0, 1);
    }
}
