package de.swfdtf.graphics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Zentraler Kamera-Koordinator mit Priority-Stack und deterministischem State-Blending ({@code #1627}).
 *
 * <p>Je {@link #update(double)} wird unter allen aktivierten {@link VirtualCamera}s die mit der höchsten Priorität
 * live geschaltet; bei Gleichstand gewinnt die Kamera, deren Priorität bzw. Aktivierung sich zuletzt geändert hat
 * (danach die zuerst registrierte). Wechselt die Live-Kamera, blendet der Brain vom eingefrorenen aktuellen
 * Ausgabezustand (auch mitten in einer laufenden Überblendung) über {@link BlendCurve} zum <em>laufenden</em>
 * Zustand der neuen Kamera — Position, Rotation, Sichtfeld und Tiefenunschärfe.</p>
 *
 * <p>Determinismus: Alle Berechnungen laufen in {@code double} mit IEEE-754-Semantik (Java 17+ ohne
 * FMA-Kontraktion), Trigonometrie ausschließlich über {@link StrictMath}, die Kurven sind Polynome. Bei festem
 * {@code dt} sind die Kameramatrizen daher auf allen Plattformen bitidentisch.</p>
 */
public final class CameraBrain {

    /** Ease-Kurve der Überblendung (Polynome, plattformunabhängig). */
    public enum BlendCurve {
        /** Harter Schnitt. */
        CUT,
        /** Linear. */
        LINEAR,
        /** Smoothstep {@code 3t² − 2t³}. */
        EASE_IN_OUT,
        /** Quadratisch beschleunigend. */
        EASE_IN,
        /** Quadratisch abbremsend. */
        EASE_OUT;

        /**
         * Wertet die Kurve aus.
         *
         * @param t Fortschritt {@code 0..1}
         * @return Gewicht {@code 0..1}
         */
        public double apply(double t) {
            double x = Math.max(0.0, Math.min(1.0, t));
            return switch (this) {
                case CUT -> 1.0;
                case LINEAR -> x;
                case EASE_IN_OUT -> x * x * (3.0 - 2.0 * x);
                case EASE_IN -> x * x;
                case EASE_OUT -> x * (2.0 - x);
            };
        }
    }

    private static final class Entry {
        private final VirtualCamera camera;
        private int lastPriority;
        private boolean lastEnabled;

        private Entry(VirtualCamera camera) {
            this.camera = camera;
            this.lastPriority = camera.priority();
            this.lastEnabled = camera.isEnabled();
        }
    }

    private final BlendCurve curve;
    private final double blendSeconds;
    private final List<Entry> entries = new ArrayList<>();
    private long stampCounter;
    private VirtualCamera live;
    private VirtualCamera.State output;
    private VirtualCamera.State blendFrom;
    private double blendElapsed;
    private boolean blending;

    /**
     * Erzeugt einen Kamera-Brain.
     *
     * @param curve        Ease-Kurve der Überblendung
     * @param blendSeconds Dauer der Überblendung in Sekunden ({@code 0} = Schnitt)
     * @throws IllegalArgumentException bei negativer Dauer
     */
    public CameraBrain(BlendCurve curve, double blendSeconds) {
        this.curve = Objects.requireNonNull(curve, "curve");
        if (!(blendSeconds >= 0.0)) {
            throw new IllegalArgumentException("blendSeconds must be >= 0");
        }
        this.blendSeconds = blendSeconds;
    }

    /**
     * Registriert eine Kamera.
     *
     * @param camera Kamera
     * @throws IllegalArgumentException bei doppeltem Namen
     */
    public void register(VirtualCamera camera) {
        for (Entry e : entries) {
            if (e.camera.name().equals(camera.name())) {
                throw new IllegalArgumentException("Kamera bereits registriert: " + camera.name());
            }
        }
        camera.setActivationStamp(++stampCounter);
        entries.add(new Entry(camera));
    }

    /**
     * Entfernt eine Kamera; war sie live, wird beim nächsten {@link #update} übergeblendet.
     *
     * @param camera Kamera
     * @return {@code true}, wenn sie registriert war
     */
    public boolean unregister(VirtualCamera camera) {
        return entries.removeIf(e -> e.camera == camera);
    }

    /**
     * Schreitet um {@code dt} fort: Prioritätswahl, ggf. Überblendungsstart, Auswertung des Ausgabezustands.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void update(double dt) {
        VirtualCamera best = null;
        for (Entry e : entries) {
            VirtualCamera c = e.camera;
            if (c.priority() != e.lastPriority || c.isEnabled() != e.lastEnabled) {
                if (c.isEnabled() && (!e.lastEnabled || c.priority() > e.lastPriority)) {
                    c.setActivationStamp(++stampCounter);
                }
                e.lastPriority = c.priority();
                e.lastEnabled = c.isEnabled();
            }
            if (c.isEnabled() && (best == null || c.priority() > best.priority()
                    || (c.priority() == best.priority() && c.activationStamp() > best.activationStamp()))) {
                best = c;
            }
        }
        if (best == null) {
            live = null;
            blending = false;
            return;
        }
        if (best != live) {
            if (live == null && output == null || curve == BlendCurve.CUT || blendSeconds == 0.0) {
                blending = false;
            } else {
                blendFrom = output;
                blendElapsed = 0.0;
                blending = true;
            }
            live = best;
        }
        if (blending) {
            blendElapsed += dt;
            double t = blendElapsed >= blendSeconds ? 1.0 : blendElapsed / blendSeconds;
            if (t >= 1.0) {
                blending = false;
                output = live.state();
            } else {
                output = blendFrom.blend(live.state(), curve.apply(t));
            }
        } else {
            output = live.state();
        }
    }

    /**
     * Liefert die Live-Kamera.
     *
     * @return Kamera oder {@code null}
     */
    public VirtualCamera liveCamera() {
        return live;
    }

    /**
     * Liefert den aktuellen (ggf. überblendeten) Ausgabezustand.
     *
     * @return Zustand oder {@code null} vor dem ersten {@link #update}
     */
    public VirtualCamera.State output() {
        return output;
    }

    /**
     * Gibt an, ob gerade übergeblendet wird.
     *
     * @return {@code true} während einer Überblendung
     */
    public boolean isBlending() {
        return blending;
    }

    /**
     * Liefert den Überblendungsfortschritt.
     *
     * @return {@code 0..1}, {@code 1} ohne laufende Überblendung
     */
    public double blendProgress() {
        return blending ? Math.min(1.0, blendElapsed / blendSeconds) : 1.0;
    }

    /**
     * Schreibt die View-Matrix des Ausgabezustands (Spaltenhauptordnung).
     *
     * @param out Ziel (16 Floats)
     * @return {@code out}
     * @throws IllegalStateException vor dem ersten {@link #update}
     */
    public float[] viewMatrix(float[] out) {
        VirtualCamera.State s = requireOutput();
        Mat3 r = s.rotation().toMat3();
        Vec3 p = s.position();
        // View = [Rᵀ | −Rᵀ·p]; Spalte j der View-Matrix = Zeile j von Rᵀ = Spalte j von R transponiert.
        out[0] = (float) r.m00();
        out[1] = (float) r.m01();
        out[2] = (float) r.m02();
        out[3] = 0.0f;
        out[4] = (float) r.m10();
        out[5] = (float) r.m11();
        out[6] = (float) r.m12();
        out[7] = 0.0f;
        out[8] = (float) r.m20();
        out[9] = (float) r.m21();
        out[10] = (float) r.m22();
        out[11] = 0.0f;
        out[12] = (float) -(r.m00() * p.x() + r.m10() * p.y() + r.m20() * p.z());
        out[13] = (float) -(r.m01() * p.x() + r.m11() * p.y() + r.m21() * p.z());
        out[14] = (float) -(r.m02() * p.x() + r.m12() * p.y() + r.m22() * p.z());
        out[15] = 1.0f;
        return out;
    }

    /**
     * Schreibt die perspektivische Projektionsmatrix (OpenGL-Konvention) des Ausgabezustands.
     *
     * @param aspect Seitenverhältnis
     * @param near   Near-Plane
     * @param far    Far-Plane
     * @param out    Ziel (16 Floats, Spaltenhauptordnung)
     * @return {@code out}
     * @throws IllegalStateException vor dem ersten {@link #update}
     */
    public float[] projectionMatrix(double aspect, double near, double far, float[] out) {
        VirtualCamera.State s = requireOutput();
        double f = 1.0 / StrictMath.tan(s.fovDegrees() * (Math.PI / 360.0));
        Arrays.fill(out, 0, 16, 0.0f);
        out[0] = (float) (f / aspect);
        out[5] = (float) f;
        out[10] = (float) ((far + near) / (near - far));
        out[11] = -1.0f;
        out[14] = (float) (2.0 * far * near / (near - far));
        return out;
    }

    /**
     * Überträgt Position, Blickpunkt und Sichtfeld des Ausgabezustands auf eine {@link Camera3D}.
     *
     * @param camera Zielkamera
     * @throws IllegalStateException vor dem ersten {@link #update}
     */
    public void applyTo(Camera3D camera) {
        VirtualCamera.State s = requireOutput();
        Vec3 p = s.position();
        Vec3 look = p.add(s.rotation().rotate(new Vec3(0.0, 0.0, -1.0)));
        camera.setPosition((float) p.x(), (float) p.y(), (float) p.z());
        camera.setLookAt((float) look.x(), (float) look.y(), (float) look.z());
        camera.setFovDegrees((float) s.fovDegrees());
    }

    private VirtualCamera.State requireOutput() {
        if (output == null) {
            throw new IllegalStateException("Noch kein Kamerazustand — update() aufrufen");
        }
        return output;
    }
}
