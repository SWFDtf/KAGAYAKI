package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;

import java.util.Objects;

/**
 * Vorschau-Zustand für Animationsclips im Studio ({@code #4840}): Frame-genaues Scrubbing, Abspielen mit
 * einstellbarer Geschwindigkeit und Kurvenabfrage einzelner Bone-Kanäle.
 *
 * <p>Scrubbing liest die Quelldaten über {@link ClipAsset#readFrame} bzw. {@link ClipAsset#value} aus, also ohne
 * Interpolation zwischen Frames. Zeitwerte werden auf den nächsten Frame-Index eingerastet, sodass {@code t = i / fps}
 * exakt Frame {@code i} ergibt. Die Phase des Abspielens bleibt als {@code double} erhalten, damit sich Rundungsfehler
 * nicht über viele Schritte summieren.</p>
 */
public final class ClipPreviewViewport {

    /** Kleinste zulässige Abspielgeschwindigkeit. */
    public static final float MIN_SPEED = 0.05f;

    /** Größte zulässige Abspielgeschwindigkeit. */
    public static final float MAX_SPEED = 4f;

    private static final double PLAY_EPSILON = 1e-6;

    private final ClipAsset clip;
    private final int frameSize;
    private int frame;
    private double playhead;
    private float speed = 1f;

    /**
     * Erzeugt die Vorschau für einen Clip, positioniert auf Frame 0.
     *
     * @param clip Quellclip
     * @throws NullPointerException wenn der Clip fehlt
     */
    public ClipPreviewViewport(ClipAsset clip) {
        this.clip = Objects.requireNonNull(clip, "clip");
        this.frameSize = clip.boneCount() * PoseBuffer.FLOATS_PER_BONE;
    }

    /**
     * Liefert den dargestellten Clip.
     *
     * @return Quellclip
     */
    public ClipAsset clip() {
        return clip;
    }

    /**
     * Liefert den aktuellen Frame-Index.
     *
     * @return Frame-Index im Bereich {@code [0, frameCount)}
     */
    public int frame() {
        return frame;
    }

    /**
     * Springt auf einen Frame. Werte außerhalb des Clips werden auf den ersten bzw. letzten Frame geklemmt.
     *
     * @param index Frame-Index
     */
    public void scrubToFrame(int index) {
        frame = Math.max(0, Math.min(index, clip.frameCount() - 1));
        playhead = frame;
    }

    /**
     * Springt auf eine Zeit in Sekunden und rastet auf den nächsten Frame ein.
     *
     * @param seconds Zeit in Sekunden (endlich)
     * @throws IllegalArgumentException bei nicht endlicher Zeit
     */
    public void scrubToTime(float seconds) {
        if (!Float.isFinite(seconds)) {
            throw new IllegalArgumentException("Zeit nicht endlich: " + seconds);
        }
        scrubToFrame((int) Math.round(seconds * (double) clip.frameRate()));
    }

    /**
     * Liefert die Werte des aktuellen Frames exakt wie in den Quelldaten.
     *
     * @param out Zielpuffer mit mindestens {@code boneCount * FLOATS_PER_BONE} Elementen
     * @throws IllegalArgumentException wenn der Puffer zu klein ist
     */
    public void readCurrentFrame(float[] out) {
        if (out.length < frameSize) {
            throw new IllegalArgumentException("Puffer zu klein: " + out.length + " < " + frameSize);
        }
        clip.readFrame(frame, out, 0);
    }

    /**
     * Liefert einen Kanal eines Bones im aktuellen Frame.
     *
     * @param bone    Bone-Index
     * @param channel Kanal-Index ({@code 0..FLOATS_PER_BONE-1})
     * @return Wert aus den Quelldaten
     */
    public float channel(int bone, int channel) {
        return clip.value(frame, bone, channel);
    }

    /**
     * Liefert die Kurve eines Bone-Kanals über alle Frames, etwa für den Kurvenanzeiger.
     *
     * @param bone    Bone-Index
     * @param channel Kanal-Index
     * @return Werte je Frame (neue Kopie)
     */
    public float[] boneCurve(int bone, int channel) {
        float[] curve = new float[clip.frameCount()];
        for (int f = 0; f < curve.length; f++) {
            curve[f] = clip.value(f, bone, channel);
        }
        return curve;
    }

    /**
     * Setzt die Abspielgeschwindigkeit.
     *
     * @param factor Faktor zwischen {@link #MIN_SPEED} und {@link #MAX_SPEED}
     * @throws IllegalArgumentException bei Werten außerhalb des Bereichs
     */
    public void setSpeed(float factor) {
        if (!(factor >= MIN_SPEED && factor <= MAX_SPEED)) {
            throw new IllegalArgumentException("Geschwindigkeit außerhalb des Bereichs: " + factor);
        }
        this.speed = factor;
    }

    /**
     * Liefert die Abspielgeschwindigkeit.
     *
     * @return Faktor
     */
    public float speed() {
        return speed;
    }

    /**
     * Schaltet den Abspielkopf um {@code dtSeconds} weiter. Der Clip läuft als Schleife über alle Frames.
     *
     * @param dtSeconds Zeitschritt in Sekunden (endlich und nicht negativ)
     * @throws IllegalArgumentException bei ungültigem Zeitschritt
     */
    public void advance(double dtSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0.0) {
            throw new IllegalArgumentException("Zeitschritt ungültig: " + dtSeconds);
        }
        int n = clip.frameCount();
        playhead += dtSeconds * clip.frameRate() * speed;
        long whole = (long) Math.floor(playhead + PLAY_EPSILON);
        frame = (int) Math.floorMod(whole, (long) n);
    }
}
