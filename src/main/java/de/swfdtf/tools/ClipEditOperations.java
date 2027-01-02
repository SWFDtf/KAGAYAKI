package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import org.joml.Quaternionf;

import java.util.Objects;

/**
 * Nicht-destruktive Clip-Bearbeitungsoperationen: Trim, Loop-Angleichung, Root-Nullung und Tempo ({@code #4884}).
 *
 * <p>Alle Methoden lassen den Eingangs-{@link ClipAsset} unverändert und liefern einen neuen Clip zurück.</p>
 */
public final class ClipEditOperations {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    /** Privater Konstruktor für statische Hilfsklasse. */
    private ClipEditOperations() {
    }

    /**
     * Schneidet einen Clip auf den Frame-Bereich {@code [startFrame, endFrame]} (beide inklusiv) zu.
     *
     * @param clip Quell-Clip
     * @param startFrame erster Frame (&ge; 0)
     * @param endFrame letzter Frame (&ge; {@code startFrame} und &lt; {@code frameCount})
     * @return neuer zugeschnittener Clip
     */
    public static ClipAsset trim(ClipAsset clip, int startFrame, int endFrame) {
        Objects.requireNonNull(clip, "clip");
        if (startFrame < 0 || endFrame < startFrame || endFrame >= clip.frameCount()) {
            throw new IllegalArgumentException("Ungültiger Trim-Bereich");
        }
        int bones = clip.boneCount();
        int newFrames = endFrame - startFrame + 1;
        float[] samples = new float[newFrames * bones * F];
        for (int f = 0; f < newFrames; f++) {
            clip.readFrame(startFrame + f, samples, f * bones * F);
        }
        return new ClipAsset(clip.name() + "_trim", bones, newFrames, clip.frameRate(), samples);
    }

    /**
     * Skaliert die Wiedergabegeschwindigkeit eines Clips über Anpassung der Abtastrate.
     *
     * @param clip Quell-Clip
     * @param speedFactor Geschwindigkeitsfaktor (&gt; 0; z. B. {@code 2.0} = doppeltes Tempo)
     * @return neuer Clip mit skalierter Rate
     */
    public static ClipAsset scaleSpeed(ClipAsset clip, float speedFactor) {
        Objects.requireNonNull(clip, "clip");
        if (!(speedFactor > 0f)) {
            throw new IllegalArgumentException("speedFactor muss > 0 sein");
        }
        int bones = clip.boneCount();
        int frames = clip.frameCount();
        float[] samples = new float[frames * bones * F];
        for (int f = 0; f < frames; f++) {
            clip.readFrame(f, samples, f * bones * F);
        }
        return new ClipAsset(clip.name() + "_spd", bones, frames, clip.frameRate() * speedFactor, samples);
    }

    /**
     * Nullt die horizontale Root-Translation ({@code X/Z}) auf die Startposition des ersten Frames.
     *
     * @param clip Quell-Clip
     * @param rootBone Index des Root-Bones
     * @return neuer Clip mit genullter horizontaler Root-Translation
     */
    public static ClipAsset zeroRootHorizontal(ClipAsset clip, int rootBone) {
        Objects.requireNonNull(clip, "clip");
        int bones = clip.boneCount();
        if (rootBone < 0 || rootBone >= bones) {
            throw new IllegalArgumentException("Ungültiger rootBone: " + rootBone);
        }
        int frames = clip.frameCount();
        float[] samples = new float[frames * bones * F];
        for (int f = 0; f < frames; f++) {
            clip.readFrame(f, samples, f * bones * F);
            int ro = (f * bones + rootBone) * F;
            samples[ro] = 0f;
            samples[ro + 2] = 0f;
        }
        return new ClipAsset(clip.name() + "_zeroRoot", bones, frames, clip.frameRate(), samples);
    }

    /**
     * Gleicht die Endpose eines Clips über die letzten {@code blendFrames} Frames glatt an die Startpose an,
     * sodass der Rotationssprung am Schleifenpunkt verschwindet.
     *
     * @param clip Quell-Clip
     * @param blendFrames Anzahl der Übergangsframes am Ende (&ge; 2 und &lt; {@code frameCount})
     * @return neuer loop-angepasster Clip
     */
    public static ClipAsset makeLoopable(ClipAsset clip, int blendFrames) {
        Objects.requireNonNull(clip, "clip");
        int frames = clip.frameCount();
        if (blendFrames < 2 || blendFrames >= frames) {
            throw new IllegalArgumentException("blendFrames muss in [2, frameCount - 1] liegen");
        }
        int bones = clip.boneCount();
        float[] samples = new float[frames * bones * F];
        for (int f = 0; f < frames; f++) {
            clip.readFrame(f, samples, f * bones * F);
        }
        Quaternionf qCur = new Quaternionf();
        Quaternionf qStart = new Quaternionf();
        Quaternionf qOut = new Quaternionf();

        int startBlend = frames - blendFrames;
        for (int i = 0; i < blendFrames; i++) {
            int f = startBlend + i;
            float u = i / (float) (blendFrames - 1);
            float w = u * u * (3f - 2f * u);
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * F;
                int s0 = b * F;
                for (int ch = 0; ch < 3; ch++) {
                    samples[o + ch] = samples[o + ch] * (1f - w) + samples[s0 + ch] * w;
                }
                qCur.set(samples[o + 3], samples[o + 4], samples[o + 5], samples[o + 6]).normalize();
                qStart.set(samples[s0 + 3], samples[s0 + 4], samples[s0 + 5], samples[s0 + 6]).normalize();
                qCur.slerp(qStart, w, qOut).normalize();
                samples[o + 3] = qOut.x;
                samples[o + 4] = qOut.y;
                samples[o + 5] = qOut.z;
                samples[o + 6] = qOut.w;
                for (int ch = 7; ch < F; ch++) {
                    samples[o + ch] = samples[o + ch] * (1f - w) + samples[s0 + ch] * w;
                }
            }
        }
        return new ClipAsset(clip.name() + "_loop", bones, frames, clip.frameRate(), samples);
    }

    /**
     * Berechnet den maximalen Rotationssprung (in Grad) zwischen dem letzten und ersten Frame eines Clips.
     *
     * @param clip Clip
     * @return größter Gelenkwinkel-Unterschied in Grad
     */
    public static float loopSeamMaxAngleDeg(ClipAsset clip) {
        Objects.requireNonNull(clip, "clip");
        int last = clip.frameCount() - 1;
        Quaternionf q0 = new Quaternionf();
        Quaternionf q1 = new Quaternionf();
        float maxDeg = 0f;
        for (int b = 0; b < clip.boneCount(); b++) {
            q0.set(clip.value(0, b, 3), clip.value(0, b, 4), clip.value(0, b, 5), clip.value(0, b, 6)).normalize();
            q1.set(clip.value(last, b, 3), clip.value(last, b, 4),
                    clip.value(last, b, 5), clip.value(last, b, 6)).normalize();
            float dot = Math.abs(q0.dot(q1));
            dot = Math.max(-1f, Math.min(1f, dot));
            float deg = (float) Math.toDegrees(2.0 * Math.acos(dot));
            if (deg > maxDeg) {
                maxDeg = deg;
            }
        }
        return maxDeg;
    }
}
