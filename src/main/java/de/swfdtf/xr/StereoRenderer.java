package de.swfdtf.xr;

import java.util.List;
import java.util.Objects;

/**
 * Stereo-Renderpfad mit Multiview ({@code #6024}): rendert beide Augen in einem Durchgang über
 * {@code OVR_multiview2} oder Layered-Rendering mit getrennten Projektionsmatrizen je Auge.
 *
 * <p>Der bevorzugte Pfad fällt automatisch zurück: {@link StereoMode#MULTIVIEW} → {@link StereoMode#LAYERED} →
 * {@link StereoMode#PER_EYE}. In den Ein-Durchgangs-Pfaden entspricht die Zahl der Draw-Calls der des Mono-Pfads;
 * nur Per-Eye verdoppelt sie. Projektionen nach OpenXR {@code XrMatrix4x4f_CreateProjectionFov} (GL-Tiefenbereich
 * −1..1), Matrizen spaltenweise.</p>
 */
public final class StereoRenderer {

    private final StereoRenderBackend backend;
    private final StereoMode mode;

    /**
     * Erzeugt den Renderer.
     *
     * @param backend Grafik-Backend
     * @param preferred bevorzugter Stereo-Pfad
     */
    public StereoRenderer(StereoRenderBackend backend, StereoMode preferred) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.mode = resolve(backend, Objects.requireNonNull(preferred, "preferred"));
    }

    private static StereoMode resolve(StereoRenderBackend backend, StereoMode preferred) {
        if (preferred == StereoMode.MONO) {
            throw new IllegalArgumentException("MONO ist kein Stereo-Pfad");
        }
        if (preferred == StereoMode.MULTIVIEW && backend.supportsMultiview()) {
            return StereoMode.MULTIVIEW;
        }
        if (preferred != StereoMode.PER_EYE && backend.supportsLayered()) {
            return StereoMode.LAYERED;
        }
        return StereoMode.PER_EYE;
    }

    /**
     * Tatsächlich verwendeter Stereo-Pfad.
     *
     * @return Pfad
     */
    public StereoMode mode() {
        return mode;
    }

    /**
     * Rendert die Szene für eine Ansicht (Desktop-/Mono-Referenz).
     *
     * @param meshes Szene
     * @param viewProjection View-Projection-Matrix
     * @return Frame-Kennzahlen
     */
    public StereoFrameStats renderMono(List<StereoMesh> meshes, float[] viewProjection) {
        backend.beginPass(1, 1, StereoMode.MONO);
        backend.setViewProjections(new float[][] {viewProjection});
        for (StereoMesh mesh : meshes) {
            backend.draw(mesh, 1);
        }
        backend.endPass();
        return new StereoFrameStats(StereoMode.MONO, meshes.size(), 1, 1);
    }

    /**
     * Rendert die Szene für beide Augen.
     *
     * @param meshes Szene
     * @param views Augen-Ansichten (genau zwei)
     * @param near nahe Clip-Ebene
     * @param far ferne Clip-Ebene
     * @return Frame-Kennzahlen
     */
    public StereoFrameStats renderStereo(List<StereoMesh> meshes, List<XrView> views, float near, float far) {
        if (views.size() != 2) {
            throw new IllegalArgumentException("Stereo erwartet genau zwei Ansichten, erhalten: " + views.size());
        }
        float[][] matrices = new float[2][];
        for (int eye = 0; eye < 2; eye++) {
            XrView view = views.get(eye);
            matrices[eye] = multiply(projectionFromFov(view.fov(), near, far), viewFromPose(view.pose()));
        }
        int draws = 0;
        switch (mode) {
            case MULTIVIEW, LAYERED -> {
                int instances = mode == StereoMode.LAYERED ? 2 : 1;
                backend.beginPass(2, 2, mode);
                backend.setViewProjections(matrices);
                for (StereoMesh mesh : meshes) {
                    backend.draw(mesh, instances);
                    draws++;
                }
                backend.endPass();
            }
            default -> {
                backend.beginPass(2, 1, StereoMode.PER_EYE);
                for (int eye = 0; eye < 2; eye++) {
                    backend.setActiveLayer(eye);
                    backend.setViewProjections(new float[][] {matrices[eye]});
                    for (StereoMesh mesh : meshes) {
                        backend.draw(mesh, 1);
                        draws++;
                    }
                }
                backend.endPass();
            }
        }
        return new StereoFrameStats(mode, draws, 1, 2);
    }

    /**
     * Projektionsmatrix aus einem asymmetrischen Sichtfeld (OpenXR, GL-Tiefenbereich −1..1).
     *
     * @param fov Sichtfeld
     * @param near nahe Clip-Ebene (&gt; 0)
     * @param far ferne Clip-Ebene (&gt; near)
     * @return spaltenweise 4×4-Matrix
     */
    public static float[] projectionFromFov(XrFov fov, float near, float far) {
        if (!(near > 0) || !(far > near)) {
            throw new IllegalArgumentException("Ungültige Clip-Ebenen");
        }
        float tanLeft = (float) Math.tan(fov.angleLeft());
        float tanRight = (float) Math.tan(fov.angleRight());
        float tanUp = (float) Math.tan(fov.angleUp());
        float tanDown = (float) Math.tan(fov.angleDown());
        float w = tanRight - tanLeft;
        float h = tanUp - tanDown;
        float[] m = new float[16];
        m[0] = 2f / w;
        m[8] = (tanRight + tanLeft) / w;
        m[5] = 2f / h;
        m[9] = (tanUp + tanDown) / h;
        m[10] = -(far + near) / (far - near);
        m[14] = -(far * (near + near)) / (far - near);
        m[11] = -1f;
        return m;
    }

    /**
     * View-Matrix (Inverse der starren Augenpose).
     *
     * @param pose Augenpose
     * @return spaltenweise 4×4-Matrix
     */
    public static float[] viewFromPose(XrPose pose) {
        float x = pose.qx();
        float y = pose.qy();
        float z = pose.qz();
        float w = pose.qw();
        float r00 = 1 - 2 * (y * y + z * z);
        float r01 = 2 * (x * y - w * z);
        float r02 = 2 * (x * z + w * y);
        float r10 = 2 * (x * y + w * z);
        float r11 = 1 - 2 * (x * x + z * z);
        float r12 = 2 * (y * z - w * x);
        float r20 = 2 * (x * z - w * y);
        float r21 = 2 * (y * z + w * x);
        float r22 = 1 - 2 * (x * x + y * y);
        float px = pose.px();
        float py = pose.py();
        float pz = pose.pz();
        float[] m = new float[16];
        // Transponierte Rotation in Spaltenform: m[col*4+row] = R^T[row][col] = R[col][row]
        m[0] = r00;
        m[1] = r01;
        m[2] = r02;
        m[4] = r10;
        m[5] = r11;
        m[6] = r12;
        m[8] = r20;
        m[9] = r21;
        m[10] = r22;
        m[12] = -(r00 * px + r10 * py + r20 * pz);
        m[13] = -(r01 * px + r11 * py + r21 * pz);
        m[14] = -(r02 * px + r12 * py + r22 * pz);
        m[15] = 1f;
        return m;
    }

    /**
     * Matrixprodukt {@code a · b} (spaltenweise).
     *
     * @param a linke Matrix
     * @param b rechte Matrix
     * @return Produkt
     */
    public static float[] multiply(float[] a, float[] b) {
        float[] r = new float[16];
        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                float sum = 0;
                for (int k = 0; k < 4; k++) {
                    sum += a[k * 4 + row] * b[col * 4 + k];
                }
                r[col * 4 + row] = sum;
            }
        }
        return r;
    }
}
