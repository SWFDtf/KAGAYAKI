package de.swfdtf.narrative;

import de.swfdtf.math.Easing;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Kamera-Rig des Stage-Directors ({@code #4238}): {@code dolly}, {@code pan}, {@code zoom}, {@code shake},
 * {@code focusTarget} und {@code letterbox} mit Easing-Kurven auf JOML-Matrizen.
 *
 * <p>Die Zeit zählt in Frames. Jede Fahrt ist ein additiver Versatz auf dem Ausgangszustand, sodass parallele
 * Fahrten sich überlagern; nach ihrem letzten Frame wird der volle Versatz exakt übernommen. Relative Befehle
 * beziehen sich auf den <em>Zielzustand</em> aller bereits gestarteten Fahrten.</p>
 */
public final class CameraRigController {

    private static final float EPSILON = 1.0e-4f;
    /** Kanäle: Position (0–2), Blickziel (3–5), FOV in Grad (6), Letterbox-Anteil (7). */
    private static final int CHANNELS = 8;

    private static final class Tween {
        private final float[] delta;
        private final int frames;
        private final Easing.EaseType ease;
        private int elapsed;

        private Tween(float[] delta, int frames, Easing.EaseType ease) {
            this.delta = delta;
            this.frames = frames;
            this.ease = ease;
        }
    }

    private final float[] base = new float[CHANNELS];
    private final List<Tween> tweens = new ArrayList<>();
    private float shakeAmplitude;
    private int shakeFrames;
    private int shakeElapsed;

    /**
     * Erzeugt ein ruhendes Rig ohne Letterbox.
     *
     * @param position Kameraposition
     * @param target   Blickziel
     * @param fovDeg   vertikaler Öffnungswinkel in Grad {@code (0, 180)}
     * @throws IllegalArgumentException falls Blickrichtung (Null oder senkrecht) oder FOV ungültig sind
     */
    public CameraRigController(Vector3f position, Vector3f target, float fovDeg) {
        base[0] = position.x;
        base[1] = position.y;
        base[2] = position.z;
        base[3] = target.x;
        base[4] = target.y;
        base[5] = target.z;
        base[6] = fovDeg;
        validate(base);
    }

    /**
     * Fährt entlang der Blickrichtung auf das Ziel zu.
     *
     * @param distance Strecke (negativ = weg vom Ziel)
     * @param frames   Dauer in Frames ({@code ≥ 1})
     * @param ease     Easing-Kurve
     * @throws IllegalArgumentException falls die Kamera das Ziel erreichen oder passieren würde
     */
    public void dolly(float distance, int frames, Easing.EaseType ease) {
        float[] goal = goal();
        Vector3f dir = direction(goal);
        if (distance >= dir.length() - EPSILON) {
            throw new IllegalArgumentException("dolly würde das Blickziel passieren: " + distance);
        }
        dir.normalize().mul(distance);
        float[] delta = new float[CHANNELS];
        delta[0] = dir.x;
        delta[1] = dir.y;
        delta[2] = dir.z;
        start(delta, frames, ease);
    }

    /**
     * Verschiebt Kamera und Blickziel parallel zur Bildebene.
     *
     * @param right  Strecke nach rechts
     * @param up     Strecke nach oben
     * @param frames Dauer in Frames ({@code ≥ 1})
     * @param ease   Easing-Kurve
     */
    public void pan(float right, float up, int frames, Easing.EaseType ease) {
        Vector3f dir = direction(goal()).normalize();
        Vector3f side = dir.cross(0f, 1f, 0f, new Vector3f()).normalize();
        Vector3f shift = side.cross(dir, new Vector3f()).mul(up).add(side.mul(right));
        float[] delta = new float[CHANNELS];
        for (int i = 0; i < 3; i++) {
            delta[i] = shift.get(i);
            delta[i + 3] = shift.get(i);
        }
        start(delta, frames, ease);
    }

    /**
     * Ändert den Öffnungswinkel.
     *
     * @param fovDeg Ziel-FOV in Grad {@code (0, 180)}
     * @param frames Dauer in Frames ({@code ≥ 1})
     * @param ease   Easing-Kurve
     */
    public void zoom(float fovDeg, int frames, Easing.EaseType ease) {
        float[] delta = new float[CHANNELS];
        delta[6] = fovDeg - goal()[6];
        start(delta, frames, ease);
    }

    /**
     * Schwenkt das Blickziel auf einen Punkt.
     *
     * @param point  neues Blickziel
     * @param frames Dauer in Frames ({@code ≥ 1})
     * @param ease   Easing-Kurve
     */
    public void focusTarget(Vector3f point, int frames, Easing.EaseType ease) {
        float[] goal = goal();
        float[] delta = new float[CHANNELS];
        for (int i = 0; i < 3; i++) {
            delta[i + 3] = point.get(i) - goal[i + 3];
        }
        start(delta, frames, ease);
    }

    /**
     * Fährt die Kinobalken.
     *
     * @param fraction Höhe je Balken als Anteil der Bildhöhe {@code [0, 0.5]}
     * @param frames   Dauer in Frames ({@code ≥ 1})
     * @param ease     Easing-Kurve
     */
    public void letterbox(float fraction, int frames, Easing.EaseType ease) {
        float[] delta = new float[CHANNELS];
        delta[7] = fraction - goal()[7];
        start(delta, frames, ease);
    }

    /**
     * Startet ein deterministisches, linear ausklingendes Wackeln; ersetzt ein laufendes.
     *
     * @param amplitude maximale Auslenkung in Welteinheiten ({@code ≥ 0})
     * @param frames    Dauer in Frames ({@code ≥ 1})
     */
    public void shake(float amplitude, int frames) {
        if (!(amplitude >= 0f) || Float.isInfinite(amplitude) || frames < 1) {
            throw new IllegalArgumentException("ungültiges shake: " + amplitude + ", " + frames);
        }
        shakeAmplitude = amplitude;
        shakeFrames = frames;
        shakeElapsed = 0;
    }

    /** Rückt das Rig um einen Frame vor. */
    public void advance() {
        for (Iterator<Tween> it = tweens.iterator(); it.hasNext(); ) {
            Tween t = it.next();
            if (++t.elapsed >= t.frames) {
                for (int i = 0; i < CHANNELS; i++) {
                    base[i] += t.delta[i];
                }
                it.remove();
            }
        }
        if (shakeElapsed < shakeFrames) {
            shakeElapsed++;
        }
    }

    /**
     * Prüft, ob keine Fahrt und kein Wackeln mehr läuft.
     *
     * @return {@code true} in Ruhe
     */
    public boolean idle() {
        return tweens.isEmpty() && shakeElapsed >= shakeFrames;
    }

    /**
     * Schreibt die View-Matrix ({@code lookAt}, Up = +Y) inklusive Wackeln.
     *
     * @param dest Zielmatrix
     * @return {@code dest}
     */
    public Matrix4f viewMatrix(Matrix4f dest) {
        float[] s = state();
        dest.setLookAt(s[0], s[1], s[2], s[3], s[4], s[5], 0f, 1f, 0f);
        if (shakeElapsed > 0 && shakeElapsed < shakeFrames) {
            float decay = shakeAmplitude * (1f - shakeElapsed / (float) shakeFrames);
            dest.translateLocal(decay * (float) Math.sin(shakeElapsed * 2.3),
                    decay * (float) Math.sin(shakeElapsed * 3.7), 0f);
        }
        return dest;
    }

    /**
     * Schreibt die Perspektivprojektion (Near 0,1, Far 1000).
     *
     * @param aspect Seitenverhältnis
     * @param dest   Zielmatrix
     * @return {@code dest}
     */
    public Matrix4f projectionMatrix(float aspect, Matrix4f dest) {
        return dest.setPerspective((float) Math.toRadians(state()[6]), aspect, 0.1f, 1000f);
    }

    /**
     * Liefert die aktuelle Kameraposition ohne Wackeln.
     *
     * @return neue Kopie
     */
    public Vector3f position() {
        float[] s = state();
        return new Vector3f(s[0], s[1], s[2]);
    }

    /**
     * Liefert das aktuelle Blickziel ohne Wackeln.
     *
     * @return neue Kopie
     */
    public Vector3f target() {
        float[] s = state();
        return new Vector3f(s[3], s[4], s[5]);
    }

    /**
     * Liefert den aktuellen Öffnungswinkel.
     *
     * @return FOV in Grad
     */
    public float fovDegrees() {
        return state()[6];
    }

    /**
     * Liefert den aktuellen Letterbox-Anteil je Balken.
     *
     * @return Anteil der Bildhöhe
     */
    public float letterboxFraction() {
        return state()[7];
    }

    private float[] state() {
        float[] s = base.clone();
        for (Tween t : tweens) {
            float e = Easing.evaluate(t.ease, t.elapsed / (float) t.frames);
            for (int i = 0; i < CHANNELS; i++) {
                s[i] += t.delta[i] * e;
            }
        }
        return s;
    }

    private float[] goal() {
        float[] s = base.clone();
        for (Tween t : tweens) {
            for (int i = 0; i < CHANNELS; i++) {
                s[i] += t.delta[i];
            }
        }
        return s;
    }

    private void start(float[] delta, int frames, Easing.EaseType ease) {
        Objects.requireNonNull(ease, "ease");
        if (frames < 1) {
            throw new IllegalArgumentException("frames muss ≥ 1 sein: " + frames);
        }
        float[] next = goal();
        for (int i = 0; i < CHANNELS; i++) {
            next[i] += delta[i];
        }
        validate(next);
        tweens.add(new Tween(delta, frames, ease));
    }

    private static Vector3f direction(float[] s) {
        return new Vector3f(s[3] - s[0], s[4] - s[1], s[5] - s[2]);
    }

    private static void validate(float[] s) {
        for (float v : s) {
            if (!Float.isFinite(v)) {
                throw new IllegalArgumentException("nicht endlicher Kamerawert");
            }
        }
        Vector3f d = direction(s);
        if (d.x * d.x + d.z * d.z < EPSILON * EPSILON) {
            throw new IllegalArgumentException("Blickrichtung darf nicht Null oder senkrecht sein");
        }
        if (s[6] <= 0f || s[6] >= 180f) {
            throw new IllegalArgumentException("FOV außerhalb (0, 180): " + s[6]);
        }
        if (s[7] < -EPSILON || s[7] > 0.5f + EPSILON) {
            throw new IllegalArgumentException("Letterbox außerhalb [0, 0.5]: " + s[7]);
        }
    }
}
